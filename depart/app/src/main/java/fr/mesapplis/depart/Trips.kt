package fr.mesapplis.depart

import android.content.Context

/** Calcul complet d'un trajet (itinéraire, horaires, coûts), créneaux et rappels. */
object Trips {

    /** D'où part la voiture : de là où elle est garée, si elle est près du point de départ. */
    fun driveFrom(s: Settings, origin: LatLng): LatLng {
        val car = s.car ?: return origin
        return if (Geo.distance(origin, car.pos) < 3000) car.pos else origin
    }

    /** Point de départ : celui du trajet, sinon la position du téléphone, sinon la maison. */
    fun originOf(ctx: Context, s: Settings, trip: Trip): LatLng =
        trip.origin?.pos ?: Places.current(ctx) ?: s.home?.pos
            ?: throw RoutingException("Position introuvable : active la localisation ou indique ton adresse dans les réglages.")

    /** Calcule le plan (appel réseau : hors du fil principal). */
    fun compute(ctx: Context, trip: Trip, now: Long = System.currentTimeMillis()): Trip {
        val store = Store(ctx)
        val s = store.settings
        val v = store.vehicle(trip.vehicleId)
        val from = driveFrom(s, originOf(ctx, s, trip))
        val route = if (trip.arriveBy) {
            Routing.routeForArrival(s, from, trip.dest.pos, trip.target, s.marginMin, trip.avoidTolls, v.energy, now)
        } else {
            Routing.route(s, RouteQuery(from, trip.dest.pos, trip.target.coerceAtLeast(now), trip.avoidTolls, v.energy), now)
        }
        val first = Planner.plan(trip, route, v, s.tollRate, s.marginMin, now)
        var noToll: Route? = null
        if (!trip.avoidTolls && first.tollCost > 0) {
            noToll = runCatching {
                Routing.route(s, RouteQuery(from, trip.dest.pos, first.driveStart.coerceAtLeast(now), true, v.energy), now)
            }.getOrNull()?.takeIf { it.distanceM > 0 }
        }
        val plan = if (noToll != null) Planner.plan(trip, route, v, s.tollRate, s.marginMin, now, noToll) else first
        return trip.copy(plan = plan)
    }

    /** Recalcule, met à jour l'agenda et les rappels, et enregistre. */
    fun refresh(ctx: Context, trip: Trip, now: Long = System.currentTimeMillis()): Trip {
        val computed = compute(ctx, trip, now)
        return apply(ctx, computed)
    }

    fun apply(ctx: Context, trip: Trip): Trip {
        val store = Store(ctx)
        val s = store.settings
        val ids = if (trip.inCalendar) {
            runCatching { CalendarSync.sync(ctx, trip, s.calendarId, store.vehicle(trip.vehicleId)) }.getOrDefault(emptyList())
        } else {
            runCatching { CalendarSync.remove(ctx, trip) }
            emptyList()
        }
        val saved = trip.copy(calendarIds = ids)
        store.save(saved)
        Reminders.schedule(ctx, saved)
        return saved
    }

    /** Ajoute ou retire les créneaux d'agenda d'un trajet déjà calculé (sans appel réseau). */
    fun setInCalendar(ctx: Context, trip: Trip, on: Boolean): Trip = apply(ctx, trip.copy(inCalendar = on))

    fun delete(ctx: Context, trip: Trip) {
        Reminders.cancel(ctx, trip)
        runCatching { CalendarSync.remove(ctx, trip) }
        Store(ctx).delete(trip.id)
    }

    /** Oublie les trajets terminés depuis plus de 3 heures (leurs créneaux restent dans l'agenda). */
    fun cleanup(ctx: Context, now: Long = System.currentTimeMillis()) {
        val store = Store(ctx)
        val old = store.trips.filter { (it.plan?.arrival ?: it.target) < now - 3 * 3_600_000L }
        if (old.isEmpty()) return
        old.forEach { Reminders.cancel(ctx, it) }
        store.trips = store.trips - old.toSet()
    }
}
