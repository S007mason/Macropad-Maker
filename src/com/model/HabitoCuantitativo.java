package com.model;
public class HabitoCuantitativo extends Habito{
    private double meta;
    private String unidad;

    public HabitoCuantitativo(int id,String nombre,String descripcion,String unidad,double meta){
        super(id, nombre, descripcion);
        this.unidad=unidad;
        this.meta=meta;
    }

    public double calcularProgreso(double valor){
        return meta;
    }

    public boolean estaCompletado(double valor){
        if(valor<meta){return false;}
        else{return true;}
    }

    public void setUnidad(String unidad){this.unidad=unidad;}
    public String getUnidad(){return this.unidad;} 

    public void setMeta(double meta){this.meta=meta;}
    public double getMeta(){return this.meta;} 
}