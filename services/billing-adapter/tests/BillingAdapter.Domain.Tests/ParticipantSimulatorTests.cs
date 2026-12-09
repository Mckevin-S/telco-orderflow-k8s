namespace BillingAdapter.Domain.Tests;

public class ParticipantSimulatorTests
{
    private readonly ParticipantSimulator _simulator =
        new(new EligibilityPolicy(["87"]), PricingCatalog.Default(), new FixedIdGenerator());

    private static SagaCommandMessage Command(string type, string offer = "FIBRE-2G", string? customer = "CUST-42",
        string? lineId = "LINE-1", string postalCode = "87000") =>
        new("CMD-1", type, "ORDER-1", customer, offer, "12 rue des Lilas", postalCode, "Limoges", lineId,
            DateTimeOffset.Parse("2026-12-09T08:00:00Z"));

    [Fact]
    public void Confirme_l_eligibilite_en_zone_fibre()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.CheckEligibility));

        Assert.Equal(ReplyTypes.EligibilityConfirmed, outcome.Reply.Type);
        Assert.Equal("ORDER-1", outcome.Reply.OrderId);
    }

    [Fact]
    public void Refuse_l_eligibilite_hors_zone_avec_un_motif()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.CheckEligibility, postalCode: "13001"));

        Assert.Equal(ReplyTypes.EligibilityRefused, outcome.Reply.Type);
        Assert.NotNull(outcome.Reply.Reason);
    }

    [Fact]
    public void Provisionne_une_ligne_et_la_declare()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.ProvisionLine));

        Assert.Equal(ReplyTypes.LineProvisioned, outcome.Reply.Type);
        Assert.Equal("LINE-TEST", outcome.Reply.LineId);
        Assert.Equal(new ProvisionedLine("LINE-TEST", "ORDER-1", "FIBRE-2G"), outcome.Line);
    }

    [Fact]
    public void Echoue_le_provisioning_quand_l_equipement_manque()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.ProvisionLine, offer: "FIBRE-2G-OUTOFSTOCK"));

        Assert.Equal(ReplyTypes.ProvisioningFailed, outcome.Reply.Type);
        Assert.Null(outcome.Line);
    }

    [Fact]
    public void Facture_au_tarif_du_catalogue()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.BillCustomer));

        Assert.Equal(ReplyTypes.CustomerBilled, outcome.Reply.Type);
        Assert.Equal("INV-TEST", outcome.Reply.InvoiceId);
        Assert.Equal(3999, outcome.Invoice!.AmountCents);
    }

    [Fact]
    public void Refuse_la_facturation_d_un_client_bloque()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.BillCustomer, customer: "BLOCKED-7"));

        Assert.Equal(ReplyTypes.BillingFailed, outcome.Reply.Type);
        Assert.Null(outcome.Invoice);
    }

    [Fact]
    public void Refuse_la_facturation_d_une_offre_sans_tarif()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.BillCustomer, offer: "FIBRE-99G"));

        Assert.Equal(ReplyTypes.BillingFailed, outcome.Reply.Type);
    }

    [Fact]
    public void Supprime_la_ligne_en_compensation()
    {
        var outcome = _simulator.Handle(Command(CommandTypes.DeprovisionLine, lineId: "LINE-77"));

        Assert.Equal(ReplyTypes.LineDeprovisioned, outcome.Reply.Type);
        Assert.Equal("LINE-77", outcome.DeprovisionedLineId);
    }

    [Fact]
    public void Rejette_une_commande_incomplete()
    {
        Assert.Throws<ArgumentException>(() => _simulator.Handle(Command(CommandTypes.BillCustomer, lineId: null)));
    }

    [Fact]
    public void Rejette_un_type_de_commande_inconnu()
    {
        Assert.Throws<ArgumentException>(() => _simulator.Handle(Command("ShipModem")));
    }
}
