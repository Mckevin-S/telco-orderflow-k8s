select
    o.order_id,
    o.customer_id,
    o.offer_code,
    o.postal_code,
    nullif(trim(o.line_id), '') as line_id,
    f.technology,
    f.monthly_price_cents
from {{ ref('orders') }} as o
left join {{ ref('offers') }} as f
    on o.offer_code = f.offer_code
