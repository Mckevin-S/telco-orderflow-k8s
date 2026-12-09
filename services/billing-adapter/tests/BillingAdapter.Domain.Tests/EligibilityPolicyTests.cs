namespace BillingAdapter.Domain.Tests;

public class EligibilityPolicyTests
{
    private readonly EligibilityPolicy _policy = new(["87", "69"]);

    [Theory]
    [InlineData("FIBRE-2G", "87000")]
    [InlineData("FIBRE-500M", "69003")]
    [InlineData("MOBILE-100GO", "13001")]
    public void Accepte_la_fibre_en_zone_ouverte_et_le_mobile_partout(string offer, string postalCode)
    {
        Assert.True(_policy.Check(offer, postalCode).IsEligible);
    }

    [Fact]
    public void Refuse_la_fibre_hors_zone_en_donnant_le_departement()
    {
        var decision = _policy.Check("FIBRE-2G", "13001");

        Assert.False(decision.IsEligible);
        Assert.Contains("13", decision.Reason);
    }

    [Fact]
    public void Refuse_une_gamme_inconnue()
    {
        Assert.False(_policy.Check("SATELLITE-1G", "87000").IsEligible);
    }

    [Fact]
    public void Exige_un_code_postal()
    {
        Assert.Throws<ArgumentException>(() => _policy.Check("FIBRE-2G", " "));
    }
}
