package com.pizzeria.app.viewmodel

import com.pizzeria.data.logic.STOCK_BAJO
import com.pizzeria.data.model.Producto.Categoria
import com.pizzeria.data.repository.PizzeriaRepository
import com.pizzeria.utils.Resultado
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConsultaViewModel(private val repo: PizzeriaRepository) : BaseViewModel() {

    // null = todas las categorías
    private val _categoria = MutableStateFlow<Categoria?>(null)
    val categoria: StateFlow<Categoria?> = _categoria.asStateFlow()

    // menú agrupado por categoría en el orden del enum
    val menu: StateFlow<Map<Categoria, List<ProductoUi>>> = repo.observar(categoria) { elegida ->
        obtenerMenu()
            .filter { elegida == null || it.categoria == elegida }
            .map { it.aUi() }
            .groupBy { it.categoria }
            .toSortedMap(compareBy { it.ordinal })
    }

    // primero lo que está por agotarse
    val inventario: StateFlow<List<StockUi>> = repo.observar {
        obtenerInventario()
            .map { (ingrediente, cantidad) -> StockUi(ingrediente, cantidad, cantidad <= STOCK_BAJO) }
            .sortedWith(compareByDescending<StockUi> { it.bajo }.thenBy { it.ingrediente })
    }

    fun elegirCategoria(nueva: Categoria?) {
        _categoria.value = nueva
    }

    fun reabastecer(ingrediente: String) = ejecutar {
        when (val resultado = repo.reabastecerIngrediente(ingrediente, UNIDADES_REABASTECER)) {
            is Resultado.Exito -> mostrarMensaje("$ingrediente: ahora hay ${resultado.valor} unidades")
            is Resultado.Error -> mostrarMensaje(resultado.mensaje)
        }
    }

    companion object {
        const val UNIDADES_REABASTECER = 5
    }
}
