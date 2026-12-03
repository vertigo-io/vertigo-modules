-- ============================================================
--   The data of the demo, as a project : the grant applications holding the answer to the form (PostgreSQL)
-- ============================================================
create sequence SEQ_DEMANDE
	start with 1000 cache 1;

create table DEMANDE
(
    DEM_ID      	 NUMERIC     	not null,
    TITRE       	 VARCHAR(100)	,
    FORMULAIRE  	 JSONB       	,
    constraint PK_DEMANDE primary key (DEM_ID)
);
