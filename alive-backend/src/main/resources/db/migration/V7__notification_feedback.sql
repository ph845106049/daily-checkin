alter table notification_task add column first_viewed_at datetime null;
alter table notification_task add column feedback_status varchar(32) null;
alter table notification_task add column feedback_at datetime null;
