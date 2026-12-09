select
    cost_date,
    lower(provider) as provider,
    lower(service_name) as service_name,
    cast(cost_eur as decimal(12, 2)) as cost_eur
from {{ ref('cloud_costs') }}
