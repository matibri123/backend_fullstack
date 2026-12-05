package com.modaexpress.auditoria.dto;

import com.modaexpress.auditoria.model.NivelSeveridad;
import com.modaexpress.auditoria.model.TipoEvento;

import java.util.Map;

public record EstadisticasResponse(

    long totalEventos,

    long eventosUltimas24Horas,

    long loginExitosos,

    long loginFallidos,

    long accesosDenegados,

    long tokensInvalidos,

    long totalAlertas,

    long alertasPendientes,

    long alertasEnRevision,

    long alertasResueltas,

    long alertasCriticas,

    long alertasAltas,

    Map<NivelSeveridad, Long> eventosPorSeveridad,

    Map<TipoEvento, Long> eventosPorTipo

) {
}