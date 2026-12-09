-- KPI quotidiens du back-office de commande.
select
    order_date,
    count(*) as orders_placed,
    count_if(current_status = 'COMPLETED') as orders_completed,
    count_if(current_status = 'REJECTED') as orders_rejected,
    count_if(current_status = 'CANCELLED') as orders_cancelled,
    count_if(not is_closed) as orders_in_progress,
    round(count_if(current_status = 'COMPLETED') / nullif(count_if(is_closed), 0), 3) as completion_rate,
    quantile_cont(lead_time_seconds, 0.5) filter (where current_status = 'COMPLETED') as lead_time_p50_seconds,
    quantile_cont(lead_time_seconds, 0.95) filter (where current_status = 'COMPLETED') as lead_time_p95_seconds,
    sum(monthly_revenue_cents) / 100.0 as new_monthly_revenue_eur
from {{ ref('fct_orders') }}
group by order_date
