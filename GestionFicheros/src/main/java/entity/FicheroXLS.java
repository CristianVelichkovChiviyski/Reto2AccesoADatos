package entity;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;

/**
 * Lectura y escritura de ficheros XLS (Excel 97-2003) con Apache POI (HSSF).
 * Se usa la primera hoja: la primera fila son las cabeceras y el resto los registros.
 */
public class FicheroXLS {

    public static class ResultadoXLS {
        private Set<String> cabeceras = new LinkedHashSet<>();
        private List< Map<String, String> > filas = new ArrayList<>();

        public Set<String> getCabeceras() {
            return cabeceras;
        }

        public List< Map<String, String> > getFilas() {
            return filas;
        }
    }

    /** Lee archivodatos.xls y devuelve cabeceras y filas para AccesoDatosA.jsp */
    public static ResultadoXLS leer(String ruta) throws Exception {
        try (Workbook libro = abrir(ruta)) {
            Sheet hoja = libro.getSheetAt(0);
            Row cabecera = filaCabecera(hoja);
            Map<Integer, String> columnas = columnas(cabecera);

            ResultadoXLS res = new ResultadoXLS();
            res.cabeceras.addAll(columnas.values());

            for (int n = cabecera.getRowNum() + 1; n <= hoja.getLastRowNum(); n++) {
                Row fila = hoja.getRow(n);
                Map<String, String> filaMap = new LinkedHashMap<>();
                boolean tieneDatos = false;

                for (Map.Entry<Integer, String> col : columnas.entrySet()) {
                    String valor = (fila == null) ? "" : texto(fila.getCell(col.getKey()));
                    filaMap.put(col.getValue(), valor);
                    tieneDatos = tieneDatos || !valor.isEmpty();
                }
                if (tieneDatos) { // se saltan las filas en blanco
                    res.filas.add(filaMap);
                }
            }
            return res;
        }
    }

    /**
     * Anade un registro al final de la primera hoja.
     *
     * @param valores valores del formulario, en el mismo orden que las columnas
     */
    public static void escribir(String ruta, String[] valores) throws Exception {
        // Generamos primero el libro completo en memoria: si algo falla,
        // el fichero original no se toca.
        ByteArrayOutputStream memoria = new ByteArrayOutputStream();

        try (Workbook libro = abrir(ruta)) {
            Sheet hoja = libro.getSheetAt(0);
            Row cabecera = filaCabecera(hoja);
            Map<Integer, String> columnas = columnas(cabecera);

            // Ultima fila con datos (ignora filas finales vacias o solo con formato)
            int ultima = hoja.getLastRowNum();
            while (ultima > cabecera.getRowNum() && estaVacia(hoja.getRow(ultima))) {
                ultima--;
            }
            Row anterior = (ultima > cabecera.getRowNum()) ? hoja.getRow(ultima) : null;
            Row nueva = hoja.createRow(ultima + 1);

            int i = 0;
            for (Integer indice : columnas.keySet()) {
                Cell celda = nueva.createCell(indice);
                // Copiamos el estilo de la fila de datos anterior
                if (anterior != null && anterior.getCell(indice) != null) {
                    celda.setCellStyle(anterior.getCell(indice).getCellStyle());
                }
                ponerValor(celda, i < valores.length ? valores[i] : "");
                i++;
            }
            libro.write(memoria);
        }

        try (FileOutputStream salida = new FileOutputStream(ruta)) {
            salida.write(memoria.toByteArray());
        }
    }

    /** Carga el libro en memoria y cierra el fichero */
    private static Workbook abrir(String ruta) throws Exception {
        File fichero = new File(ruta);
        if (!fichero.exists()) {
            throw new Exception("No existe el fichero XLS: " + ruta);
        }
        try (InputStream entrada = new FileInputStream(fichero)) {
            return new HSSFWorkbook(entrada);
        }
    }

    private static Row filaCabecera(Sheet hoja) throws Exception {
        Row cabecera = hoja.getRow(hoja.getFirstRowNum());
        if (cabecera == null || estaVacia(cabecera)) {
            throw new Exception("El fichero XLS esta vacio y no se pueden detectar las columnas");
        }
        return cabecera;
    }

    /** Indice de columna -> nombre de la cabecera, en orden */
    private static Map<Integer, String> columnas(Row cabecera) {
        Map<Integer, String> columnas = new LinkedHashMap<>();
        for (Cell celda : cabecera) {
            String nombre = texto(celda);
            if (!nombre.isEmpty()) {
                columnas.put(celda.getColumnIndex(), nombre);
            }
        }
        return columnas;
    }

    private static boolean estaVacia(Row fila) {
        if (fila == null) {
            return true;
        }
        for (Cell celda : fila) {
            if (!texto(celda).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /** Convierte cualquier celda a texto (2025 se muestra "2025" y no "2025.0") */
    private static String texto(Cell celda) {
        if (celda == null) {
            return "";
        }
        CellType tipo = celda.getCellType();
        if (tipo == CellType.FORMULA) {
            tipo = celda.getCachedFormulaResultType(); // ultimo resultado guardado por Excel
        }
        switch (tipo) {
            case STRING:
                return celda.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(celda)) {
                    return celda.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                return BigDecimal.valueOf(celda.getNumericCellValue())
                        .stripTrailingZeros().toPlainString();
            case BOOLEAN:
                return String.valueOf(celda.getBooleanCellValue());
            default:
                return "";
        }
    }

    /**
     * Guarda como numero lo que sea un numero (admite 96.5 y 96,5) y el resto como texto.
     * Mas de 15 cifras se dejan como texto, porque Excel perderia precision.
     */
    private static void ponerValor(Cell celda, String valor) {
        if (valor.matches("-?\\d+([.,]\\d+)?") && valor.replaceAll("\\D", "").length() <= 15) {
            celda.setCellValue(Double.parseDouble(valor.replace(',', '.')));
        } else {
            celda.setCellValue(valor);
        }
    }
}
