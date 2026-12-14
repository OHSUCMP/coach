create table medication_flag (
    id int not null auto_increment primary key,
    rxClass varchar(10) not null,
    label varchar(30) not null,
    backgroundColor char(7) not null,
    textColor char(7) not null,
    lastRefreshed datetime
);

insert into medication_flag (id, rxClass, label, backgroundColor, textColor) values
    (1, 'C02', 'Antihypertensives', '#66FFCC', '#000000'),
    (2, 'C03', 'Diuretics', '#66FFCC', '#000000'),
    (3, 'C07', 'Beta Blockers', '#66FFCC', '#000000'),
    (4, 'C08', 'Calcium Channel Blockers', '#66FFCC', '#000000'),
    (5, 'C09', 'ARBs and ACE Inhibitors', '#66FFCC', '#000000'),
    (6, 'C10', 'Lipid Modifying Agents', '#99CCFF', '#FFFFFF');

create table rx_class_member (
    id int not null auto_increment primary key,
    rxClass varchar(10) not null,
    rxCui varchar(10) not null,
    name varchar(1000) not null,
    tty varchar(10) not null,
    created datetime not null default current_timestamp,
    updated datetime not null default current_timestamp on update current_timestamp,
    constraint rcm_c1 unique (rxClass, rxCui)
);

create index idxRxClass on rx_class_member(rxClass);
