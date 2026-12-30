create index idx_event_created_id on safety_event(created_at, id);
create index idx_event_status_created_id on safety_event(status, created_at, id);
