
    alter table abbonamento_attivita 
       drop 
       foreign key FK3nex183s8kp29ax6kb481jvis;

    alter table abbonamento_attivita 
       drop 
       foreign key FK7slwjgyb7wchv5gnm07g9m6v1;

    alter table abbonamento_socio 
       drop 
       foreign key FK22uaw7830fw71duo88vg10i3m;

    alter table socio_palestra 
       drop 
       foreign key FK6vuimd1p9npmb28l93wouo0rn;

    drop table if exists abbonamento_attivita;

    drop table if exists abbonamento_socio;

    drop table if exists attività_palestra;

    drop table if exists `certificato medico`;

    drop table if exists messaggi_systema;

    drop table if exists persone_angular;

    drop table if exists socio_palestra;

    drop table if exists utente;
