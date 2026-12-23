alter table book
    add column format text
        not null default 'paperback';

alter table book
    alter column format drop default;
