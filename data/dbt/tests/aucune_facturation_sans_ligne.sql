-- Aucun revenu ne doit être compté pour une commande non terminée.
select order_id
from {{ ref('fct_orders') }}
where monthly_revenue_cents > 0
  and current_status <> 'COMPLETED'
