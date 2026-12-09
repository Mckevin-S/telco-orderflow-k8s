namespace BillingAdapter.Domain;

/// <summary>
/// Éligibilité simulée : la fibre n'est ouverte que dans certains départements,
/// le mobile partout ; toute autre gamme est refusée.
/// </summary>
public sealed class EligibilityPolicy
{
    private readonly HashSet<string> _fibreDepartments;

    public EligibilityPolicy(IEnumerable<string> fibreDepartments)
    {
        _fibreDepartments = new HashSet<string>(fibreDepartments, StringComparer.Ordinal);
    }

    public EligibilityDecision Check(string offerCode, string postalCode)
    {
        ArgumentException.ThrowIfNullOrWhiteSpace(offerCode);
        ArgumentException.ThrowIfNullOrWhiteSpace(postalCode);

        if (offerCode.StartsWith("MOBILE", StringComparison.Ordinal))
        {
            return EligibilityDecision.Eligible();
        }

        if (!offerCode.StartsWith("FIBRE", StringComparison.Ordinal))
        {
            return EligibilityDecision.Refused($"Offre inconnue : {offerCode}");
        }

        var department = postalCode.Length >= 2 ? postalCode[..2] : postalCode;
        return _fibreDepartments.Contains(department)
            ? EligibilityDecision.Eligible()
            : EligibilityDecision.Refused($"Adresse hors zone fibre (département {department})");
    }
}

public sealed record EligibilityDecision(bool IsEligible, string? Reason)
{
    public static EligibilityDecision Eligible() => new(true, null);
    public static EligibilityDecision Refused(string reason) => new(false, reason);
}
