package com.dao;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.PreparedStatement;
public class DBConnection {
    
    static String url = "jdbc:sqlite:HABQUAD.db";

    
    public static Connection obtenerConexion() {
    	 Connection conexion = null;
    	try {	
            conexion = DriverManager.getConnection(url);
            System.out.println("Conexión exitosa a la base de datos");
    		         
        } catch (SQLException /*| ClassNotFoundException */e) {
            System.out.println("Error al conectar a la base de datos: " + e.getMessage());
        }	
    	
    	return conexion;
    }

    
    

    public static void inicializarBD(){
        
        String query = """
           
                CREATE TABLE IF NOT EXISTS Habitos (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                nombre VARCHAR(40),
                descripcion VARCHAR(120),
                fechaInicio DATE,
                activo BOOLEAN DEFAULT 1,
                tipo Varchar(50),
                objetivo double
                );
            
            """;
        try(Connection con = DBConnection.obtenerConexion();
            PreparedStatement ps =con.prepareStatement(query);

        )
        
        {
          

            ps.executeUpdate();
        }
        catch (SQLException e){
            e.printStackTrace();
        }

    }
}
