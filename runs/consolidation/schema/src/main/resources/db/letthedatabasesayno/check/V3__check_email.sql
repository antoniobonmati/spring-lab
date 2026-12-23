alter table account
    add constraint account_email_check
    check (email like '%@%');
