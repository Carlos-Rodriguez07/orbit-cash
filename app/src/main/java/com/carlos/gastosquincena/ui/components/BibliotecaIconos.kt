package com.carlos.gastosquincena.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Fastfood
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalCafe
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalGroceryStore
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SportsSoccer
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.Work
import androidx.compose.ui.graphics.vector.ImageVector

/** La [clave] se guarda en la base de datos: no cambiarla una vez publicada. */
data class IconoBiblioteca(val clave: String, val descripcion: String, val vector: ImageVector)

/** Clave preseleccionada al crear una categoría. */
const val CLAVE_ICONO_INICIAL = "categoria"

val BibliotecaIconos: List<IconoBiblioteca> = listOf(
    IconoBiblioteca(CLAVE_ICONO_INICIAL, "General", Icons.Outlined.Category),
    IconoBiblioteca("carrito", "Compras", Icons.Outlined.ShoppingCart),
    IconoBiblioteca("bolsa", "Bolsa de compras", Icons.Outlined.ShoppingBag),
    IconoBiblioteca("super", "Supermercado", Icons.Outlined.LocalGroceryStore),
    IconoBiblioteca("restaurante", "Restaurante", Icons.Outlined.Restaurant),
    IconoBiblioteca("comida_rapida", "Comida rápida", Icons.Outlined.Fastfood),
    IconoBiblioteca("cafe", "Café", Icons.Outlined.LocalCafe),
    IconoBiblioteca("bar", "Bar", Icons.Outlined.LocalBar),
    IconoBiblioteca("pastel", "Pastel", Icons.Outlined.Cake),
    IconoBiblioteca("bus", "Autobús", Icons.Outlined.DirectionsBus),
    IconoBiblioteca("carro", "Carro", Icons.Outlined.DirectionsCar),
    IconoBiblioteca("gasolina", "Gasolina", Icons.Outlined.LocalGasStation),
    IconoBiblioteca("moto", "Moto", Icons.Outlined.TwoWheeler),
    IconoBiblioteca("taxi", "Taxi", Icons.Outlined.LocalTaxi),
    IconoBiblioteca("avion", "Viajes", Icons.Outlined.Flight),
    IconoBiblioteca("casa", "Casa", Icons.Outlined.Home),
    IconoBiblioteca("luz", "Electricidad", Icons.Outlined.Bolt),
    IconoBiblioteca("agua", "Agua", Icons.Outlined.WaterDrop),
    IconoBiblioteca("wifi", "Internet", Icons.Outlined.Wifi),
    IconoBiblioteca("celular", "Celular", Icons.Outlined.PhoneAndroid),
    IconoBiblioteca("tv", "Televisión", Icons.Outlined.Tv),
    IconoBiblioteca("lavanderia", "Lavandería", Icons.Outlined.LocalLaundryService),
    IconoBiblioteca("herramientas", "Reparaciones", Icons.Outlined.Build),
    IconoBiblioteca("tarjeta", "Tarjeta", Icons.Outlined.CreditCard),
    IconoBiblioteca("banco", "Banco", Icons.Outlined.AccountBalance),
    IconoBiblioteca("ahorro", "Ahorro", Icons.Outlined.Savings),
    IconoBiblioteca("efectivo", "Efectivo", Icons.Outlined.Payments),
    IconoBiblioteca("billetera", "Billetera", Icons.Outlined.AccountBalanceWallet),
    IconoBiblioteca("dinero", "Dinero", Icons.Outlined.AttachMoney),
    IconoBiblioteca("trabajo", "Trabajo", Icons.Outlined.Work),
    IconoBiblioteca("escuela", "Escuela", Icons.Outlined.School),
    IconoBiblioteca("libro", "Libros", Icons.AutoMirrored.Outlined.MenuBook),
    IconoBiblioteca("computadora", "Computadora", Icons.Outlined.Computer),
    IconoBiblioteca("hospital", "Salud", Icons.Outlined.LocalHospital),
    IconoBiblioteca("medicina", "Medicinas", Icons.Outlined.Medication),
    IconoBiblioteca("gimnasio", "Gimnasio", Icons.Outlined.FitnessCenter),
    IconoBiblioteca("belleza", "Cuidado personal", Icons.Outlined.Spa),
    IconoBiblioteca("corte", "Peluquería", Icons.Outlined.ContentCut),
    IconoBiblioteca("ropa", "Ropa", Icons.Outlined.Checkroom),
    IconoBiblioteca("mascota", "Mascotas", Icons.Outlined.Pets),
    IconoBiblioteca("bebe", "Hijos", Icons.Outlined.ChildCare),
    IconoBiblioteca("cine", "Cine", Icons.Outlined.Movie),
    IconoBiblioteca("videojuegos", "Videojuegos", Icons.Outlined.SportsEsports),
    IconoBiblioteca("musica", "Música", Icons.Outlined.MusicNote),
    IconoBiblioteca("deporte", "Deporte", Icons.Outlined.SportsSoccer),
    IconoBiblioteca("fiesta", "Fiestas", Icons.Outlined.Celebration),
    IconoBiblioteca("regalo", "Regalos", Icons.Outlined.CardGiftcard),
    IconoBiblioteca("playa", "Vacaciones", Icons.Outlined.BeachAccess),
    IconoBiblioteca("parque", "Aire libre", Icons.Outlined.Park)
)

private val IconosPorClave = BibliotecaIconos.associateBy { it.clave }

fun iconoPorClave(clave: String): IconoBiblioteca? = IconosPorClave[clave]
