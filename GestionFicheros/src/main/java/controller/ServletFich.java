package controller;

import java.io.IOException;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import entity.FicheroCSV;
import entity.FicheroJSON;
import entity.FicheroXML;
import entity.FicheroRDF;
import entity.FicheroXLS;
import entity.ManejadorGenerico;

/*
 * Flujo: TratamientoFich.jsp -> ServletFich -> AccesoDatosA.jsp (o Error.jsp si falla)
 */
@WebServlet("/ServletFich")
public class ServletFich extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect("TratamientoFich.jsp");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        try {
            String formato = request.getParameter("formato");
            String accion = request.getParameter("accion"); // "lectura" o "escritura"

            if (formato == null || accion == null) {
                throw new Exception("Faltan el formato o la accion en el formulario");
            }

            if (formato.equals("XML")) {
                String ruta = getServletContext().getRealPath("/datos/archivodatos.xml");
                if (ruta == null) {
                    throw new Exception("No se pudo localizar el fichero archivodatos.xml en el servidor");
                }

                if (accion.equals("lectura")) {
                    // LECTURA con SAX -> tabla en AccesoDatosA.jsp
                    ManejadorGenerico m = FicheroXML.leer(ruta);
                    request.setAttribute("cabeceras", m.getCabeceras());
                    request.setAttribute("filas", m.getFilas());
                    request.getRequestDispatcher("AccesoDatosA.jsp").forward(request, response);

                } else if (accion.equals("escritura")) {
                    // ESCRITURA con SAX -> se abre el fichero para ver el registro nuevo
                    String[] valores = new String[4]; // Variable1, Valor1, PERIODO, VALOR
                    for (int i = 0; i < valores.length; i++) {
                        String v = request.getParameter("dato" + (i + 1));
                        if (v == null || v.trim().isEmpty()) {
                            throw new Exception("Error de validacion: el campo DATO" + (i + 1)
                                    + " esta vacio. Los campos no pueden estar vacios");
                        }
                        valores[i] = v.trim();
                    }
                    FicheroXML.escribir(ruta, valores);
                    response.setContentType("text/xml;charset=UTF-8");
                    java.nio.file.Files.copy(java.nio.file.Paths.get(ruta), response.getOutputStream());

                } else {
                    throw new Exception("Accion no valida: " + accion);
                }

            } else if (formato.equals("JSON")) {
                String ruta = getServletContext().getRealPath("/datos/archivodatos.json");
                if (ruta == null) {
                    throw new Exception("No se pudo localizar el fichero archivodatos.json en el servidor");
                }

                if (accion.equals("lectura")) {
                    // LECTURA con JSON -> enviamos a la tabla de AccesoDatosA.jsp
                    FicheroJSON.ResultadoJSON res = FicheroJSON.leer(ruta);
                    request.setAttribute("cabeceras", res.getCabeceras());
                    request.setAttribute("filas", res.getFilas());
                    request.getRequestDispatcher("AccesoDatosA.jsp").forward(request, response);

                } else if (accion.equals("escritura")) {
                    // ESCRITURA con JSON -> validamos los 4 campos del JSON, guardamos y mostramos el fichero
                    String[] valores = new String[4];
                    for (int i = 0; i < valores.length; i++) {
                        String v = request.getParameter("dato" + (i + 1));
                        if (v == null || v.trim().isEmpty()) {
                            throw new Exception("Error de validacion: el campo DATO" + (i + 1)
                                    + " esta vacio. Para JSON debes rellenar de DATO1 a DATO4");
                        }
                        valores[i] = v.trim();
                    }
                    FicheroJSON.escribir(ruta, valores);
                    response.setContentType("application/json;charset=UTF-8");
                    java.nio.file.Files.copy(java.nio.file.Paths.get(ruta), response.getOutputStream());

                } else {
                    throw new Exception("Accion no valida: " + accion);
                }

            } else if (formato.equals("RDF")) {
                String ruta = getServletContext().getRealPath("/datos/archivodatos.rdf");
                if (ruta == null) {
                    throw new Exception("No se pudo localizar el fichero archivodatos.rdf en el servidor");
                }

                FicheroRDF fichRDF = new FicheroRDF(ruta);
                if (accion.equals("lectura")) {
                    FicheroRDF.ResultadoRDF res = fichRDF.leer();
                    request.setAttribute("cabeceras", res.getCabeceras());
                    request.setAttribute("filas", res.getFilas());
                    request.getRequestDispatcher("AccesoDatosA.jsp").forward(request, response);

                } else if (accion.equals("escritura")) {
                    String[] datos = new String[4];
                    for (int i = 0; i < 4; i++) {
                        datos[i] = request.getParameter("dato" + (i + 1));
                    }

                    fichRDF.escribir(datos);

                    response.setContentType("text/xml;charset=UTF-8");
                    java.nio.file.Files.copy(java.nio.file.Paths.get(ruta), response.getOutputStream());

                } else {
                    throw new Exception("Accion no valida: " + accion);
                }

            } else if (formato.equals("CSV")) {
                String ruta = getServletContext().getRealPath("/datos/archivodatos.csv");
                if (ruta == null) {
                    throw new Exception("No se pudo localizar el fichero archivodatos.csv en el servidor");
                }

                if (accion.equals("lectura")) {
                    // LECTURA CSV -> tabla en AccesoDatosA.jsp
                    FicheroCSV.ResultadoCSV res = FicheroCSV.leer(ruta);
                    request.setAttribute("cabeceras", res.getCabeceras());
                    request.setAttribute("filas", res.getFilas());
                    request.getRequestDispatcher("AccesoDatosA.jsp").forward(request, response);

                } else if (accion.equals("escritura")) {
                    // ESCRITURA CSV -> validamos los 4 campos (Variable1, Valor1, PERIODO, VALOR)
                    String[] valores = new String[4];
                    for (int i = 0; i < valores.length; i++) {
                        String v = request.getParameter("dato" + (i + 1));
                        if (v == null || v.trim().isEmpty()) {
                            throw new Exception("Error de validacion: el campo DATO" + (i + 1)
                                    + " esta vacio. Para CSV debes rellenar de DATO1 a DATO4");
                        }
                        valores[i] = v.trim();
                    }

                    FicheroCSV.escribir(ruta, valores);

                    // Devolvemos el CSV actualizado en pantalla
                    response.setContentType("text/plain;charset=UTF-8");
                    java.nio.file.Files.copy(java.nio.file.Paths.get(ruta), response.getOutputStream());

                } else {
                    throw new Exception("Accion no valida: " + accion);
                }

            } else if (formato.equals("XLS")) {
                String ruta = getServletContext().getRealPath("/datos/archivodatos.xls");
                if (ruta == null) {
                    throw new Exception("No se pudo localizar el fichero archivodatos.xls en el servidor");
                }

                if (accion.equals("lectura")) {
                    // LECTURA XLS -> tabla en AccesoDatosA.jsp
                    FicheroXLS.ResultadoXLS res = FicheroXLS.leer(ruta);
                    request.setAttribute("cabeceras", res.getCabeceras());
                    request.setAttribute("filas", res.getFilas());
                    request.getRequestDispatcher("AccesoDatosA.jsp").forward(request, response);

                } else if (accion.equals("escritura")) {
                    // ESCRITURA XLS -> validamos los 4 campos (Variable1, Valor1, PERIODO, VALOR)
                    String[] valores = new String[4];
                    for (int i = 0; i < valores.length; i++) {
                        String v = request.getParameter("dato" + (i + 1));
                        if (v == null || v.trim().isEmpty()) {
                            throw new Exception("Error de validacion: el campo DATO" + (i + 1)
                                    + " esta vacio. Para XLS debes rellenar de DATO1 a DATO4");
                        }
                        valores[i] = v.trim();
                    }

                    FicheroXLS.escribir(ruta, valores);

                    // El XLS es binario: el navegador lo descarga para abrirlo en Excel
                    response.setContentType("application/vnd.ms-excel");
                    response.setHeader("Content-Disposition", "attachment; filename=\"archivodatos.xls\"");
                    java.nio.file.Files.copy(java.nio.file.Paths.get(ruta), response.getOutputStream());

                } else {
                    throw new Exception("Accion no valida: " + accion);
                }

            } else {
                throw new Exception("Formato no soportado todavia: " + formato);
            }

        } catch (Exception e) {
            request.setAttribute("error", e.getClass().getSimpleName() + ": " + e.getMessage());
            request.getRequestDispatcher("Error.jsp").forward(request, response);
        }
    }
}