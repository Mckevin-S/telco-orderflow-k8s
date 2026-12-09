-- Fait commande : délais par étape (en secondes) et issue.
select
    l.order_id,
    o.customer_id,
    o.offer_code,
    o.technology,
    o.line_id,
    l.current_status,
    l.failure_reason,
    l.is_closed,
    cast(l.placed_at as date) as order_date,
    l.placed_at,
    l.closed_at,
    datediff('second', l.placed_at, l.eligibility_confirmed_at) as eligibility_seconds,
    datediff('second', l.eligibility_confirmed_at, l.line_provisioned_at) as provisioning_seconds,
    datediff('second', l.placed_at, l.closed_at) as lead_time_seconds,
    case when l.current_status = 'COMPLETED' then o.monthly_price_cents else 0 end as monthly_revenue_cents
from {{ ref('int_order_lifecycle') }} as l
inner join {{ ref('stg_orders') }} as o
    on l.order_id = o.order_id
