create table admin_user (
    id bigint auto_increment primary key,
    username varchar(64) not null,
    password_hash varchar(255) not null,
    display_name varchar(64) not null,
    status varchar(32) not null,
    created_at datetime not null,
    updated_at datetime not null,
    constraint uk_admin_user_username unique (username)
);
