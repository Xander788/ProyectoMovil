package com.example.tarea2

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.Espresso.onData
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.hamcrest.Matchers.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FlujoTareasTest {
    @Test
    fun agregarConsultarEditarYEliminarDesdePantallas() {
        val nombre = "Prueba interfaz " + System.currentTimeMillis()
        val editado = nombre + " editada"
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        try {
            ActivityScenario.launch(InicioActivity::class.java).use {
                onView(withId(R.id.btnNueva)).perform(click())
                onView(withId(R.id.etNombre)).perform(typeText(nombre), closeSoftKeyboard())
                onView(withId(R.id.etDescripcion)).perform(typeText("Limpiar la mesa"), closeSoftKeyboard())
                onView(withId(R.id.btnFecha)).perform(scrollTo(), click())
                onView(withId(android.R.id.button1)).perform(click())
                onView(withId(R.id.spPrioridad)).perform(scrollTo(), click())
                onData(allOf(instanceOf(String::class.java), equalTo("Alta"))).perform(click())
                onView(withId(R.id.btnAgregarCategoria)).perform(scrollTo(), click())
                onView(withHint("Ej. Jardinería")).perform(typeText(nombre), closeSoftKeyboard())
                onView(withId(android.R.id.button1)).perform(click())
                onView(withId(R.id.spCategoriaTarea))
                    .check(matches(withSpinnerText(nombre)))
                onView(withId(R.id.btnGuardar)).perform(scrollTo(), click())

                onData(containsString(nombre)).inAdapterView(withId(R.id.lvTareas)).perform(click())
                onView(withId(R.id.tvNombre)).check(matches(withText(nombre)))
                onView(withId(R.id.btnEditar)).perform(scrollTo(), click())
                onView(withId(R.id.etNombre)).perform(scrollTo(), replaceText(editado), closeSoftKeyboard())
                onView(withId(R.id.btnGuardar)).perform(scrollTo(), click())
                onView(withId(R.id.tvNombre)).check(matches(withText(editado)))

                onView(withId(R.id.btnEliminar)).perform(scrollTo(), click())
                onView(withText("Cancelar")).perform(click())
                onView(withId(R.id.tvNombre)).check(matches(withText(editado)))
                onView(withId(R.id.btnEliminar)).perform(scrollTo(), click())
                onView(withId(android.R.id.button1)).perform(click())
                onView(withId(R.id.lvTareas)).check(matches(isDisplayed()))
            }
        } finally {
            // Limpia únicamente el registro creado por esta prueba.
            val repositorio = TareaRepositorio(context)
            repositorio.obtenerTareas().filter { it.nombre == nombre || it.nombre == editado }
                .forEach { repositorio.eliminarTarea(it.id) }
            repositorio.writableDatabase.delete("categorias", "nombre = ?", arrayOf(nombre))
            repositorio.close()
        }
    }
}
