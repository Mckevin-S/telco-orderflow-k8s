using System.Net;
using System.Net.Http.Json;
using System.Text.Json;
using Microsoft.AspNetCore.Mvc.Testing;

namespace BillingAdapter.Api.Tests;

public class ApiTests(WebApplicationFactory<Program> factory) : IClassFixture<WebApplicationFactory<Program>>
{
    [Fact]
    public async Task Expose_la_sante_du_service()
    {
        var response = await factory.CreateClient().GetAsync("/health");

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
    }

    [Fact]
    public async Task Traite_une_commande_par_http_puis_expose_la_facture()
    {
        var client = factory.CreateClient();
        var orderId = Guid.NewGuid().ToString();

        var response = await client.PostAsJsonAsync("/api/commands", new
        {
            messageId = Guid.NewGuid().ToString(), commandType = "BillCustomer", orderId,
            customerId = "CUST-42", offerCode = "MOBILE-20GO", lineId = "LINE-1",
            occurredAt = DateTimeOffset.UtcNow,
        });

        Assert.Equal(HttpStatusCode.OK, response.StatusCode);
        var body = await response.Content.ReadFromJsonAsync<JsonElement>();
        Assert.Equal("CUSTOMER_BILLED", body.GetProperty("reply").GetProperty("type").GetString());

        var invoice = await client.GetFromJsonAsync<JsonElement>($"/api/invoices/{orderId}");
        Assert.Equal(999, invoice.GetProperty("amountCents").GetInt64());
    }

    [Fact]
    public async Task Repond_400_a_une_commande_incomplete()
    {
        var response = await factory.CreateClient().PostAsJsonAsync("/api/commands", new
        {
            messageId = Guid.NewGuid().ToString(), commandType = "BillCustomer", orderId = "O-1",
            offerCode = "FIBRE-2G", occurredAt = DateTimeOffset.UtcNow,
        });

        Assert.Equal(HttpStatusCode.BadRequest, response.StatusCode);
    }
}
