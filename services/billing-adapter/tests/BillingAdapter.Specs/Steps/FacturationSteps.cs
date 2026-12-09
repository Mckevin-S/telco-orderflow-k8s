using BillingAdapter.Domain;
using Reqnroll;

namespace BillingAdapter.Specs.Steps;

[Binding]
public sealed class FacturationSteps
{
    private ParticipantSimulator? _simulator;
    private ParticipantOutcome? _outcome;

    private sealed class Ids : IIdGenerator
    {
        public string NextMessageId() => Guid.NewGuid().ToString();
        public string NextLineId() => "LINE-SPEC";
        public string NextInvoiceId() => "INV-SPEC";
    }

    [Given("la zone fibre ouverte dans le département {string}")]
    public void GivenZone(string department) =>
        _simulator = new ParticipantSimulator(new EligibilityPolicy([department]), PricingCatalog.Default(), new Ids());

    [When("je reçois {string} pour l'offre {string} au code postal {string}")]
    public void WhenEligibility(string type, string offer, string postalCode) =>
        _outcome = _simulator!.Handle(new SagaCommandMessage(Guid.NewGuid().ToString(), type, "ORDER-1", null,
            offer, "1 rue", postalCode, "Ville", null, DateTimeOffset.UtcNow));

    [When("je reçois {string} pour le client {string} et l'offre {string}")]
    public void WhenBilling(string type, string customer, string offer) =>
        _outcome = _simulator!.Handle(new SagaCommandMessage(Guid.NewGuid().ToString(), type, "ORDER-1", customer,
            offer, null, null, null, "LINE-1", DateTimeOffset.UtcNow));

    [Then("je réponds {string}")]
    public void ThenReply(string type) => Assert.Equal(type, _outcome!.Reply.Type);

    [Then("je réponds {string} avec le motif {string}")]
    public void ThenReplyWithReason(string type, string reason)
    {
        Assert.Equal(type, _outcome!.Reply.Type);
        Assert.Equal(reason, _outcome.Reply.Reason);
    }

    [Then("le montant facturé est de {long} centimes")]
    public void ThenAmount(long cents) => Assert.Equal(cents, _outcome!.Invoice!.AmountCents);
}
