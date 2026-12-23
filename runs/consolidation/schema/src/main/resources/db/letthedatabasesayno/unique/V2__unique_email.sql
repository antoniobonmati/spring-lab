alter table account
    add constraint account_email_key
    unique (email);
