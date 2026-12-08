package com.modaexpress.resenas.dto;

import com.modaexpress.resenas.model.Resena;
import java.util.List;

public record ResumenProductoResenasResponse(
    String productoId,
    long totalResenas,
    double promedioCalificacion,
    long calcePequeno,
    long calceJusto,
    long calceGrande,
    List<Resena> resenas
) {}