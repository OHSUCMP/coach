drop table if exists medication_flag;
create table medication_flag (
    id int not null identity(1,1) primary key,
    rxClass varchar(10) not null,
    label varchar(30) not null,
    backgroundColor char(7) not null,
    textColor char(7) not null,
    lastRefreshed datetime
);

insert into medication_flag (rxClass, label, backgroundColor, textColor) values
    ( 'C02', 'Antihypertensives', '#66FFCC', '#000000'),
    ('C03', 'Diuretics', '#66FFCC', '#000000'),
    ('C07', 'Beta Blockers', '#66FFCC', '#000000'),
    ('C08', 'Calcium Channel Blockers', '#66FFCC', '#000000'),
    ('C09', 'ARBs and ACE Inhibitors', '#66FFCC', '#000000'),
    ('C10', 'Lipid Modifying Agents', '#99CCFF', '#FFFFFF');

drop table if exists rx_class_member;
create table rx_class_member (
    id int not null identity(1,1) primary key,
    rxClass varchar(10) not null,
    rxCui varchar(10) not null,
    name varchar(1000) not null,
    tty varchar(10) not null,
    created datetime not null constraint c_rx_class_member_created default current_timestamp,
    updated datetime not null constraint c_rx_class_member_updated default current_timestamp,
    constraint rcm_c1 unique (rxClass, rxCui)
);

create index idxRxClass on rx_class_member(rxClass);
