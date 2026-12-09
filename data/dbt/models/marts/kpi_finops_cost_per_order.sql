-- FinOps : coût de la plateforme rapporté aux commandes abouties, par jour et par fournisseur.
with costs as (
    select
        cost_date,
        provider,
        sum(cost_eur) as cost_eur
    from {{ ref('stg_cloud_costs') }}
    group by cost_date, provider
),

completed as (
    select
        order_date,
        orders_completed
    from {{ ref('kpi_daily_orders') }}
)

select
    c.cost_date,
    c.provider,
    c.cost_eur,
    coalesce(o.orders_completed, 0) as orders_completed,
    round(c.cost_eur / nullif(o.orders_completed, 0), 2) as cost_per_completed_order_eur
from costs as c
left join completed as o
    on c.cost_date = o.order_date
