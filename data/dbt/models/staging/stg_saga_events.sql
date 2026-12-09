-- Une ligne par transition ; les événements redélivrés (même commande, même état, même instant) sont dédupliqués.
with source as (
    select * from {{ ref('saga_events') }}
),

deduplicated as (
    select
        event_id,
        order_id,
        status,
        nullif(trim(reason), '') as reason,
        occurred_at,
        row_number() over (
            partition by order_id, status, occurred_at
            order by event_id
        ) as occurrence
    from source
)

select
    event_id,
    order_id,
    status,
    reason,
    occurred_at
from deduplicated
where occurrence = 1
