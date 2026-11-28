package com.model;

import java.time.LocalDate;
public abstract class Habito{
    private int id;
    private String nombre;
    private String descripcion;
    private LocalDate fechaInicio;
    private boolean activo;

    public Habito(int id,String nombre,String descripcion){
        this.id=id;
        this.nombre=nombre;
        this.descripcion=descripcion;
        this.fechaInicio=LocalDate.now();
        this.activo=true;
    }
    public int getId(){return this.id;}

    public String getNombre(){return this.nombre;}
    public void setNombre(String nombre){this.nombre=nombre;}

    public String getDescripcion(){return this.descripcion;}
    public void setDescripcion(String descripcion){this.descripcion=descripcion;}

    public LocalDate getFechaInicio(){return this.fechaInicio;}
    public void setFechaInicio(LocalDate fechaInicio){this.fechaInicio=fechaInicio;}

    public boolean getActivo(){return this.activo;}
    public void setActivo(boolean activo){this.activo=activo;}

    public abstract boolean estaCompletado(double valor);

}