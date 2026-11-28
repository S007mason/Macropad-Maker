package com.dao;

import com.model.Habito;
import java.sql.*;
import java.time.*;
import java.io.IOException;
import com.dao.HabitoDAO;
import com.dao.DBConnection;
import com.model.Habito;
public class HabitoDAO {
    
    public void crearHabito(Habito habito) throws SQLException{
        String query = "insert into Habitos(nombre,descripcion,fecha_inicio,activo) values (?,?,?,?)";

        try(Connection con = DBConnection.obtenerConexion();
            PreparedStatement ps =con.prepareStatement(query);

        )
        
        {
           
            ps.setString(1, habito.getNombre());
            ps.setString(2, habito.getDescripcion());
            ps.setString(3, habito.getFechaInicio().toString());
            ps.setBoolean(4, habito.getActivo());

            ps.executeUpdate();
        }
        catch (SQLException e){
            e.printStackTrace();
        }
    }

    public void borrarHabito(int id) throws SQLException{
        String query = "delete from Habitos where id=(?)";
        try(Connection con = DBConnection.obtenerConexion();
            PreparedStatement ps =con.prepareStatement(query);
        )
        
        {
            
            ps.setInt(1, id);
            ps.executeQuery();
        }
        catch (SQLException e){

        }
    }

    public void consultarHabitos() throws SQLException{
        String query = "select * from Habitos";
        try(Connection con = DBConnection.obtenerConexion();
            PreparedStatement ps =con.prepareStatement(query);
           ResultSet rs = ps.executeQuery();
        )
        
        {
            while (rs.next()) {
                System.out.println(rs.getString("nombre"));
            }
            


        

          
        }
        catch (SQLException e){
            e.printStackTrace();
        }
    }
}
