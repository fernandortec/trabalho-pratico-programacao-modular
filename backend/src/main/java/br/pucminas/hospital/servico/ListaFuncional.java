package br.pucminas.hospital.servico;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** Composes reusable filters and sort orders for small hospital result sets. */
public final class ListaFuncional {
    private ListaFuncional() { }

    public static <T> List<T> filtrarEOrdenar(
            List<T> itens, Predicate<T> filtro, Comparator<T> ordenacao) {
        Stream<T> resultado = Objects.requireNonNull(itens).stream()
                .filter(Objects.requireNonNull(filtro));
        if (ordenacao != null) resultado = resultado.sorted(ordenacao);
        return resultado.toList();
    }
}
