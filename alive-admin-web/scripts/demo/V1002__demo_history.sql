-- Fictional, resolved cases for the local seven-day view. Not included in the backend artifact.
create local temporary table demo_history (
    uid bigint, nickname varchar(20), days_ago int, missed int, outcome varchar(24)
);
insert into demo_history values
    (3, '何星野', 6, 5, 'CLOSED'), (4, '王真', 6, 3, 'SAFE_CONFIRMED'),
    (5, '安怡', 5, 4, 'SAFE_CONFIRMED'), (6, '郑小北', 5, 3, 'CLOSED'),
    (7, '陈默', 5, 4, 'SAFE_CONFIRMED'), (8, '苏禾', 5, 3, 'SAFE_CONFIRMED'),
    (9, '林真', 4, 3, 'CLOSED'),
    (10, '方宁', 3, 3, 'SAFE_CONFIRMED'), (11, '徐远', 3, 4, 'CLOSED'),
    (12, '陈一帆', 3, 4, 'SAFE_CONFIRMED'), (13, '李文', 2, 3, 'SAFE_CONFIRMED'),
    (14, '吴月', 2, 3, 'CLOSED'), (15, '周一桐', 2, 3, 'SAFE_CONFIRMED'),
    (16, '江南', 2, 5, 'SAFE_CONFIRMED'), (17, '林晓晴', 2, 3, 'SAFE_CONFIRMED'),
    (18, '沈知夏', 1, 3, 'CLOSED'), (19, '许墨', 1, 4, 'SAFE_CONFIRMED');

set @base_utc = cast(formatdatetime(current_timestamp, 'yyyy-MM-dd HH:mm:ss', 'en', 'UTC') as timestamp);
insert into user_account (id, mobile, mobile_masked, password_hash, display_name, status, language_code,
                          timezone, created_at, updated_at)
select uid, concat('1380000', 4000 + uid), concat('138****', 4000 + uid), 'unused', nickname, 'ACTIVE',
       'zh-CN', 'Asia/Shanghai', dateadd('DAY', -30, @base_utc), @base_utc from demo_history;

insert into safety_event (user_id, event_date, missed_days, trigger_type, status, closed_at, created_at, updated_at)
select uid, dateadd('DAY', -days_ago, current_date), missed, 'MISSED_CHECKIN_THRESHOLD', outcome,
       dateadd('DAY', -days_ago, @base_utc),
       dateadd('MINUTE', -uid, dateadd('DAY', -days_ago, @base_utc)), dateadd('DAY', -days_ago, @base_utc)
from demo_history;

insert into checkin_record (user_id, checkin_date, checkin_time, timezone, created_at, updated_at)
select uid, cast(dateadd('HOUR', 8, @base_utc) as date), @base_utc, 'Asia/Shanghai', @base_utc, @base_utc
from demo_history;
drop table demo_history;
