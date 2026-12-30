-- Only loaded by --demo and Playwright in-memory databases.
insert into user_account (mobile, mobile_masked, password_hash, display_name, status, language_code,
                          timezone, created_at, updated_at)
values ('13800001111', '138****1111', 'unused', '林小满', 'ACTIVE', 'zh-CN',
        'Asia/Shanghai', dateadd('DAY', -5, current_timestamp), current_timestamp);
