alter table notification_task add column access_token varchar(128) null;
create unique index uk_notification_access_token on notification_task(access_token);
