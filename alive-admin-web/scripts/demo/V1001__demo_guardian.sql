-- Ephemeral demo only. Application timestamps are persisted in UTC.
set @now_utc = formatdatetime(current_timestamp, 'yyyy-MM-dd HH:mm:ss', 'en', 'UTC');

insert into user_account (id, mobile, mobile_masked, password_hash, display_name, status, language_code,
                          timezone, created_at, updated_at)
values (2, '13800002222', '138****2222', 'unused', '陈安', 'ACTIVE', 'zh-CN',
        'Asia/Shanghai', dateadd('DAY', -4, cast(@now_utc as timestamp)), @now_utc);
insert into guardian_binding (user_id, guardian_name, relation_type, mobile, mobile_masked, status,
                              verified_at, created_at, updated_at)
values (2, '小林', '朋友', '13900003333', '139****3333', 'BOUND', @now_utc, @now_utc, @now_utc);

insert into safety_event (id, user_id, event_date, missed_days, trigger_type, status, created_at, updated_at)
values (1, 2, current_date, 4, 'MISSED_CHECKIN_THRESHOLD', 'NOTIFIED', @now_utc, @now_utc);
insert into notification_task (business_type, business_id, receiver_type, receiver_target, channel, locale,
                               template_code, send_status, retry_count, access_token, sent_at, created_at, updated_at)
values ('SAFETY_EVENT', 1, 'GUARDIAN', '13900003333', 'SMS', 'zh-CN',
        'safety.missed.checkin', 'SENT', 0, '${demotoken}', @now_utc, @now_utc, @now_utc);
