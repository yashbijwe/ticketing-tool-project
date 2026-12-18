INSERT INTO audit_logs (
    id,
    organization_id,
    actor_user_id,
    action,
    entity_type,
    entity_id,
    entity_key,
    summary,
    new_values,
    created_at
)
SELECT
    gen_random_uuid(),
    project.organization_id,
    actor.id,
    'PROJECT_CREATED',
    'PROJECT',
    project.id,
    project.project_key,
    'Project ' || project.project_key || ' created',
    jsonb_build_object('name', project.name),
    project.created_at
FROM projects project
LEFT JOIN users actor
    ON actor.organization_id = project.organization_id
   AND LOWER(actor.email) = LOWER(project.created_by)
WHERE NOT EXISTS (
    SELECT 1
    FROM audit_logs existing
    WHERE existing.organization_id = project.organization_id
      AND existing.entity_type = 'PROJECT'
      AND existing.entity_id = project.id
      AND existing.action = 'PROJECT_CREATED'
);

INSERT INTO audit_logs (
    id,
    organization_id,
    actor_user_id,
    action,
    entity_type,
    entity_id,
    entity_key,
    summary,
    new_values,
    created_at
)
SELECT
    gen_random_uuid(),
    ticket.organization_id,
    ticket.reporter_user_id,
    'TICKET_CREATED',
    'TICKET',
    ticket.id,
    ticket.ticket_key,
    'Ticket ' || ticket.ticket_key || ' created',
    jsonb_build_object('title', ticket.title),
    ticket.created_at
FROM tickets ticket
WHERE NOT EXISTS (
    SELECT 1
    FROM audit_logs existing
    WHERE existing.organization_id = ticket.organization_id
      AND existing.entity_type = 'TICKET'
      AND existing.entity_id = ticket.id
      AND existing.action = 'TICKET_CREATED'
);

INSERT INTO audit_logs (
    id,
    organization_id,
    actor_user_id,
    action,
    entity_type,
    entity_id,
    entity_key,
    summary,
    new_values,
    created_at
)
SELECT
    gen_random_uuid(),
    request.organization_id,
    request.requester_user_id,
    'SUPPORT_REQUEST_CREATED',
    'SUPPORT_REQUEST',
    request.id,
    request.request_number,
    'Support request ' || request.request_number || ' created',
    jsonb_build_object('subject', request.subject),
    request.created_at
FROM support_requests request
WHERE NOT EXISTS (
    SELECT 1
    FROM audit_logs existing
    WHERE existing.organization_id = request.organization_id
      AND existing.entity_type = 'SUPPORT_REQUEST'
      AND existing.entity_id = request.id
      AND existing.action = 'SUPPORT_REQUEST_CREATED'
);
