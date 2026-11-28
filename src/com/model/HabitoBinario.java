package com.model;
public class HabitoBinario extends Habito{


    

    public HabitoBinario(int id,String nombre,String descripcion){
        super(id, nombre, descripcion);
    }


    public double calcularProgreso(double valor){
        if(valor==0){return 0;}
        else{return 1;}
    }

    public boolean estaCompletado(double valor){
        if(valor==0){return false;}
        else{return true;}
    }

}