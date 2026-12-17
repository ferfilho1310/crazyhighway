package com.games.crazyhighway.core

/** Formato do carro do jogador (só visual: a colisão é igual para todos). */
enum class CarShape { HATCH, SEDAN, PICKUP, TAXI, SPORT, POLICE, VAN, SUPER }

data class CarModel(
    val id: String,
    val shape: CarShape,
    val bodyColor: Int,
    val accentColor: Int,
    val price: Int,
)

object CarCatalog {
    val cars: List<CarModel> = listOf(
        CarModel("popular", CarShape.HATCH, 0xFFE24B4A.toInt(), 0xFFFAC775.toInt(), 0),
        CarModel("hatch_azul", CarShape.SEDAN, 0xFF2F7FD6.toInt(), 0xFFB5D4F4.toInt(), 150),
        CarModel("picape", CarShape.PICKUP, 0xFF4E9A2A.toInt(), 0xFFC0DD97.toInt(), 300),
        CarModel("taxi", CarShape.TAXI, 0xFFF2C230.toInt(), 0xFF2C2C2C.toInt(), 500),
        CarModel("esportivo", CarShape.SPORT, 0xFFF59E0B.toInt(), 0xFF2C2C2C.toInt(), 800),
        CarModel("viatura", CarShape.POLICE, 0xFFF4F4F4.toInt(), 0xFF1F3B73.toInt(), 1200),
        CarModel("van_retro", CarShape.VAN, 0xFF35B3A6.toInt(), 0xFFF4F4F4.toInt(), 1800),
        CarModel("supercarro", CarShape.SUPER, 0xFF7B3FE4.toInt(), 0xFF1A1A1A.toInt(), 2500),
    )

    val default: CarModel get() = cars.first()

    fun byId(id: String?): CarModel = cars.firstOrNull { it.id == id } ?: default
}

/** Saldo de cones e carros liberados. Imutável: cada operação devolve o novo estado. */
data class Wallet(
    val cones: Int = 0,
    val unlocked: Set<String> = setOf(CarCatalog.default.id),
    val selected: String = CarCatalog.default.id,
) {
    sealed interface BuyResult {
        data class Bought(val wallet: Wallet) : BuyResult
        data class NotEnough(val missing: Int) : BuyResult
        data object AlreadyOwned : BuyResult
        data object UnknownCar : BuyResult
    }

    fun owns(id: String): Boolean = id in unlocked

    fun earn(amount: Int): Wallet = copy(cones = cones + amount.coerceAtLeast(0))

    fun buy(id: String): BuyResult {
        val car = CarCatalog.cars.firstOrNull { it.id == id } ?: return BuyResult.UnknownCar
        if (owns(id)) return BuyResult.AlreadyOwned
        if (cones < car.price) return BuyResult.NotEnough(car.price - cones)
        return BuyResult.Bought(copy(cones = cones - car.price, unlocked = unlocked + id, selected = id))
    }

    fun select(id: String): Wallet = if (owns(id)) copy(selected = id) else this
}
