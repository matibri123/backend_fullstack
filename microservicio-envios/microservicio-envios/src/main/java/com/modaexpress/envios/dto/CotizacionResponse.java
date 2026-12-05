package com.modaexpress.envios.dto;
import java.time.LocalDate;
public record CotizacionResponse(String region, String comuna, String tipoDespacho, Integer costo, Integer diasEstimados, LocalDate fechaEstimada) {}
