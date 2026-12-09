-- Cycle de vie d'une commande : horodatage de chaque étape et état final.
with events as (
    select * from {{ ref('stg_saga_events') }}
),

pivoted as (
    select
        order_id,
        min(case when status = 'PENDING_ELIGIBILITY' then occurred_at end) as placed_at,
        min(case when status = 'PENDING_PROVISIONING' then occurred_at end) as eligibility_confirmed_at,
        min(case when status = 'PENDING_BILLING' then occurred_at end) as line_provisioned_at,
        min(case when status in ('COMPLETED', 'REJECTED', 'CANCELLED') then occurred_at end) as closed_at,
        max(occurred_at) as last_event_at
    from events
    group by order_id
),

last_status as (
    select
        order_id,
        status as current_status,
        reason as failure_reason
    from events
    qualify row_number() over (partition by order_id order by occurred_at desc, event_id desc) = 1
)

select
    p.order_id,
    p.placed_at,
    p.eligibility_confirmed_at,
    p.line_provisioned_at,
    p.closed_at,
    l.current_status,
    l.failure_reason,
    p.closed_at is not null as is_closed
from pivoted as p
inner join last_status as l
    on p.order_id = l.order_id
