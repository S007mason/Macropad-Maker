CREATE database HABQUAD;

USE HABQUAD;

CREATE TABLE Habitos(
	id  INT AUTO_INCREMENT PRIMARY KEY,
  	nombre VARCHAR(40),
  	descripcion VARCHAR(120),
  	fechaInicio DATE,
  	activo BOOLEAN default true
);