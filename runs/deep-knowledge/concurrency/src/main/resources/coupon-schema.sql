drop table if exists coupon; -- each start tries an unused coupon again
create table coupon (code text primary key, redeemed_by text);
insert into coupon (code) values ('WELCOME');
