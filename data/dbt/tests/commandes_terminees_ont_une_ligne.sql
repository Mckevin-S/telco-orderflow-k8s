-- Règle métier de la saga : une commande terminée a forcément une ligne provisionnée.
select order_id
from {{ ref('fct_orders') }}
where current_status = 'COMPLETED'
  and line_id is null
