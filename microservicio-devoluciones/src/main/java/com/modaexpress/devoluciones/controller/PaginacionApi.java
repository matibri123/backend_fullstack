package com.modaexpress.devoluciones.controller;

import com.modaexpress.devoluciones.exception.OperacionInvalidaException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PaginacionApi {

    private static final int MAXIMO_REGISTROS = 100;

    private static final int MAXIMA_PAGINA = 10000;

    private PaginacionApi() {
    }

    public static Pageable crear(int pagina, int tamano) {

        if (pagina < 0 || pagina > MAXIMA_PAGINA) {

            throw new OperacionInvalidaException(
                "Numero de pagina fuera del limite permitido"
            );
        }

        if (tamano < 1 || tamano > MAXIMO_REGISTROS) {

            throw new OperacionInvalidaException(
                "El tamano debe estar entre 1 y 100"
            );
        }

        return PageRequest.of(
            pagina,
            tamano,
            Sort.by(Sort.Direction.DESC, "id")
        );
    }
}
