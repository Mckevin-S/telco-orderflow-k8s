package com.mckevin.orderflow.order.adapter.in.web;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DisplayName("API REST des commandes")
class OrderControllerIT {

    @Autowired
    private MockMvc mvc;

    private String placeOrder() throws Exception {
        String body = """
                {"customerId":"CUST-42","offerCode":"fibre-2g","street":"12 rue des Lilas",
                 "postalCode":"87000","city":"Limoges"}""";
        String json = mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING_ELIGIBILITY"))
                .andExpect(jsonPath("$.offerCode").value("FIBRE-2G"))
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.id");
    }

    private void reply(String id, String json) throws Exception {
        mvc.perform(post("/api/orders/{id}/saga-replies", id).contentType(MediaType.APPLICATION_JSON).content(json))
                .andExpect(status().isOk());
    }

    @Test
    void deroule_la_saga_complete_par_l_api() throws Exception {
        String id = placeOrder();

        reply(id, "{\"type\":\"ELIGIBILITY_CONFIRMED\"}");
        reply(id, "{\"type\":\"LINE_PROVISIONED\",\"lineId\":\"LINE-001\"}");
        reply(id, "{\"type\":\"CUSTOMER_BILLED\",\"invoiceId\":\"INV-001\"}");

        mvc.perform(get("/api/orders/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.lineId").value("LINE-001"))
                .andExpect(jsonPath("$.invoiceId").value("INV-001"));
        mvc.perform(get("/api/orders/{id}/saga-commands", id))
                .andExpect(jsonPath("$", contains("CheckEligibility", "ProvisionLine", "BillCustomer")));
    }

    @Test
    void signale_un_doublon_sans_erreur() throws Exception {
        String id = placeOrder();
        reply(id, "{\"type\":\"ELIGIBILITY_CONFIRMED\"}");

        mvc.perform(post("/api/orders/{id}/saga-replies", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"ELIGIBILITY_CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.outcome").value("IGNORED_DUPLICATE"));
    }

    @Test
    void refuse_une_transition_impossible_avec_un_409() throws Exception {
        String id = placeOrder();
        reply(id, "{\"type\":\"ELIGIBILITY_CONFIRMED\"}");

        mvc.perform(post("/api/orders/{id}/cancel", id))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Transition de commande impossible"));
    }

    @Test
    void refuse_un_code_postal_invalide_avec_un_400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerId":"CUST-42","offerCode":"FIBRE-2G","street":"12 rue des Lilas",
                         "postalCode":"870","city":"Limoges"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void repond_404_pour_une_commande_inconnue() throws Exception {
        mvc.perform(get("/api/orders/{id}", "00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound());
    }
}
