alter table customer
    add column country text;

update customer set country =
    case city
        when 'Madrid' then 'ES'
        when 'Lyon' then 'FR'
        when 'Porto' then 'PT'
    end;

alter table customer
    alter column country set not null;
