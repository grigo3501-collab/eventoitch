-- =============================================================
--  EventoITCH - Script DDL de la base de datos
--  Motor: MySQL 8.0 (Azure Database for MySQL)
--  Base de datos: tspproyecto
--  Contiene: creacion de la base, 15 tablas, llaves primarias,
--  llaves unicas y llaves foraneas.
-- =============================================================

CREATE DATABASE IF NOT EXISTS tspproyecto
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE tspproyecto;

-- ---------------------------  TABLAS  ---------------------------

CREATE TABLE agendas (
    estatus integer,
    fecha_fin date not null,
    fecha_inicio date not null,
    hora_fin time(0) not null,
    hora_inicio time(0) not null,
    id_agenda integer not null auto_increment,
    id_espacio integer,
    id_evento integer,
    estado_disponibilidad enum ('CANCELADO','CONFIRMADO','RESERVADO'),
    primary key (id_agenda)
) engine=InnoDB;

CREATE TABLE asistencias (
    asistio bit,
    estatus integer,
    id_asistencia integer not null auto_increment,
    id_evento integer,
    id_inscripcion integer,
    id_usuario integer,
    fecha_hora_entrada datetime(6),
    metodo_validacion enum ('MANUAL','QR'),
    primary key (id_asistencia)
) engine=InnoDB;

CREATE TABLE autenticaciones (
    id_autenticacion integer not null auto_increment,
    usuario_id integer not null,
    ultimo_acceso datetime(6),
    rol varchar(20) not null,
    username varchar(50) not null,
    password_hash varchar(100) not null,
    primary key (id_autenticacion)
) engine=InnoDB;

CREATE TABLE categorias (
    estatus integer,
    id_categoria integer not null auto_increment,
    color_identificador varchar(7),
    nombre varchar(100) not null,
    descripcion varchar(255),
    primary key (id_categoria)
) engine=InnoDB;

CREATE TABLE climas (
    alerta_riesgo bit,
    codigo_clima integer,
    estatus integer,
    fecha_pronostico date,
    id_clima integer not null auto_increment,
    id_evento integer,
    latitud float(53),
    longitud float(53),
    probabilidad_lluvia integer,
    temperatura float(53),
    temperatura_minima float(53),
    velocidad_viento float(53),
    fecha_consulta datetime(6),
    fecha_decision datetime(6),
    condicion_climatica varchar(60),
    ciudad varchar(100),
    motivo_riesgo varchar(255),
    decision enum ('CAMBIAR_UBICACION','CANCELAR','MANTENER','NO_APLICA','PENDIENTE','REPROGRAMAR'),
    primary key (id_clima)
) engine=InnoDB;

CREATE TABLE codigos_qr (
    fue_usado bit,
    id_codigo_qr integer not null auto_increment,
    id_inscripcion integer,
    fecha_expiracion datetime(6),
    fecha_generacion datetime(6),
    codigo_hash varchar(64) not null,
    qr_imagen_base64_url LONGTEXT,
    primary key (id_codigo_qr)
) engine=InnoDB;

CREATE TABLE constancias (
    dias_asistidos integer,
    dias_evento integer,
    estatus integer,
    id_constancia integer not null auto_increment,
    id_evento integer,
    id_inscripcion integer,
    id_usuario integer,
    fecha_emision datetime(6),
    folio_unico varchar(30) not null,
    url_documentopdf varchar(150),
    plantilla_usada enum ('CLASICA','MODERNA'),
    primary key (id_constancia)
) engine=InnoDB;

CREATE TABLE dias_excepcion (
    estatus integer,
    fecha date not null,
    id_dia_excepcion integer not null auto_increment,
    motivo varchar(150),
    primary key (id_dia_excepcion)
) engine=InnoDB;

CREATE TABLE espacios (
    capacidad integer,
    es_al_aire_libre bit,
    estatus integer,
    id_espacio integer not null auto_increment,
    nombre varchar(100) not null,
    foto_lugar varchar(150),
    ubicacion_fisica varchar(150),
    estado enum ('DISPONIBLE','MANTENIMIENTO'),
    tipo enum ('AUDITORIO','AULA','CANCHA','LABORATORIO'),
    primary key (id_espacio)
) engine=InnoDB;

CREATE TABLE eventos (
    cupo_maximo integer,
    es_al_aire_libre bit,
    estatus integer,
    id_categoria integer,
    id_espacio integer,
    id_evento integer not null auto_increment,
    porcentaje_asistencia integer,
    organizador varchar(100),
    titulo varchar(150) not null,
    descripcion varchar(500),
    estado enum ('CAMBIO_UBICACION','CANCELADO','EN_RIESGO','FINALIZADO','MANTENIDO','PROGRAMADO','REPROGRAMADO'),
    primary key (id_evento)
) engine=InnoDB;

CREATE TABLE inscripciones (
    id_evento integer,
    id_inscripcion integer not null auto_increment,
    id_usuario integer,
    fecha_inscripcion datetime(6),
    estado varchar(20),
    primary key (id_inscripcion)
) engine=InnoDB;

CREATE TABLE notificaciones (
    estatus integer,
    id_notificacion integer not null auto_increment,
    id_usuario integer,
    leido bit,
    fecha_envio datetime(6),
    titulo varchar(150) not null,
    mensaje varchar(500),
    tipo enum ('EMAIL','SISTEMA'),
    primary key (id_notificacion)
) engine=InnoDB;

CREATE TABLE reportes (
    estatus integer,
    id_reporte integer not null auto_increment,
    fecha_generacion datetime(6),
    datos_resumen varchar(1000),
    parametros_filtro varchar(255),
    tipo_reporte enum ('GENERAL','POR_EVENTO'),
    primary key (id_reporte)
) engine=InnoDB;

CREATE TABLE tipos_usuario (
    id_tipo_usuario integer not null auto_increment,
    nombre varchar(20) not null,
    descripcion varchar(200),
    primary key (id_tipo_usuario)
) engine=InnoDB;

CREATE TABLE usuarios (
    estado integer,
    id_tipo_usuario integer,
    id_usuario integer not null auto_increment,
    rfc varchar(13),
    telefono varchar(15),
    numero_control varchar(20),
    nombre varchar(80) not null,
    apellidos varchar(100) not null,
    carrera varchar(100),
    email varchar(150),
    fotografia varchar(255),
    primary key (id_usuario)
) engine=InnoDB;


-- ---------------------  LLAVES UNICAS Y FORANEAS  ---------------------
ALTER TABLE autenticaciones 
   add constraint UKgyhgn6v8mlmx38m39yef2h1gc unique (usuario_id);

ALTER TABLE autenticaciones 
   add constraint UKp6q65wjjtu149pdnnc2mvdphl unique (username);

ALTER TABLE codigos_qr 
   add constraint UKa48snyvbtkoa0on85cyx7dfq1 unique (id_inscripcion);

ALTER TABLE codigos_qr 
   add constraint UK9haqv3om9vbwnfq1vdb0an8bu unique (codigo_hash);

ALTER TABLE constancias 
   add constraint UKfvcl30h29y4ko4d7ajyp9892i unique (folio_unico);

ALTER TABLE dias_excepcion 
   add constraint UKp2dkrtnejf2hfvhqmty7aeuns unique (fecha);

ALTER TABLE tipos_usuario 
   add constraint UKfwqke2mas5r7letr6r7rwt3ad unique (nombre);

ALTER TABLE usuarios 
   add constraint UKo3r4jl7l6gk2rwd9r4v9mv2dt unique (rfc);

ALTER TABLE usuarios 
   add constraint UK7atxvfsqitddvx062injf1kij unique (numero_control);

ALTER TABLE agendas 
   add constraint FK5nkjhq61lwocs4o1gn5wcmp7b 
   foreign key (id_espacio) 
   references espacios (id_espacio);

ALTER TABLE agendas 
   add constraint FKo14bqv9v3sd858me7bbs2oyuu 
   foreign key (id_evento) 
   references eventos (id_evento);

ALTER TABLE asistencias 
   add constraint FKfy1flqytbs79oku96ykortrym 
   foreign key (id_evento) 
   references eventos (id_evento);

ALTER TABLE asistencias 
   add constraint FK24ou7t09np4rgrxurchyw577h 
   foreign key (id_inscripcion) 
   references inscripciones (id_inscripcion);

ALTER TABLE asistencias 
   add constraint FKrchhqotm32tqyycaxbioxlb5i 
   foreign key (id_usuario) 
   references usuarios (id_usuario);

ALTER TABLE autenticaciones 
   add constraint FK8cki47fnjukstwmapxo7wy52u 
   foreign key (usuario_id) 
   references usuarios (id_usuario);

ALTER TABLE climas 
   add constraint FKi9y2b1v3ohehhdh8k1qam64wo 
   foreign key (id_evento) 
   references eventos (id_evento);

ALTER TABLE codigos_qr 
   add constraint FKewp5ut9sohyh6sd66pqenln63 
   foreign key (id_inscripcion) 
   references inscripciones (id_inscripcion);

ALTER TABLE constancias 
   add constraint FKc3kotncqbenvahgroitbkjfqo 
   foreign key (id_evento) 
   references eventos (id_evento);

ALTER TABLE constancias 
   add constraint FKsyhyvgrunkefxvek8wgjfhovk 
   foreign key (id_inscripcion) 
   references inscripciones (id_inscripcion);

ALTER TABLE constancias 
   add constraint FK9f79vo8ju04a1hwbde1xp5gt 
   foreign key (id_usuario) 
   references usuarios (id_usuario);

ALTER TABLE eventos 
   add constraint FK88feq8digy9ct07ryw5yndb4t 
   foreign key (id_categoria) 
   references categorias (id_categoria);

ALTER TABLE eventos 
   add constraint FKk1ofpuekypqblhfwc4cv4wqsu 
   foreign key (id_espacio) 
   references espacios (id_espacio);

ALTER TABLE inscripciones 
   add constraint FKaggcm2hb8xtoce89p96vm8ndq 
   foreign key (id_evento) 
   references eventos (id_evento);

ALTER TABLE inscripciones 
   add constraint FKb8p9mtsaog816n0pvw70tve16 
   foreign key (id_usuario) 
   references usuarios (id_usuario);

ALTER TABLE notificaciones 
   add constraint FKrr0ikjdv4qycj44q3lohskm4k 
   foreign key (id_usuario) 
   references usuarios (id_usuario);

ALTER TABLE usuarios 
   add constraint FKd651q4e8cc8rlxpdfb3xduq2w 
   foreign key (id_tipo_usuario) 
   references tipos_usuario (id_tipo_usuario);
