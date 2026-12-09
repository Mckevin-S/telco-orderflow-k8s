namespace BillingAdapter.Domain;

/// <summary>Tarifs mensuels en centimes d'euro TTC.</summary>
public sealed class PricingCatalog
{
    private readonly IReadOnlyDictionary<string, long> _monthlyPriceCents;

    public PricingCatalog(IReadOnlyDictionary<string, long> monthlyPriceCents)
    {
        _monthlyPriceCents = monthlyPriceCents;
    }

    public static PricingCatalog Default() => new(new Dictionary<string, long>
    {
        ["FIBRE-500M"] = 2999,
        ["FIBRE-2G"] = 3999,
        ["FIBRE-8G"] = 4999,
        ["MOBILE-20GO"] = 999,
        ["MOBILE-100GO"] = 1599,
    });

    public bool TryGetMonthlyPrice(string offerCode, out long priceCents) =>
        _monthlyPriceCents.TryGetValue(offerCode, out priceCents);
}
