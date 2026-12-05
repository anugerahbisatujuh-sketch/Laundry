package com.example.data

import com.example.model.Customer
import com.example.model.FinanceEntry
import com.example.model.Laundry
import com.example.model.LaundryOrder
import com.example.model.LaundryService
import com.example.model.OrderLineItem
import com.example.model.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.IOException

data class LocalData(
    val laundry: Laundry? = null,
    val services: List<LaundryService> = emptyList(),
    val customers: List<Customer> = emptyList(),
    val orders: List<LaundryOrder> = emptyList(),
    val finance: List<FinanceEntry> = emptyList(),
    val lastOrderNumber: Long = 0L,
)

/** Menyimpan seluruh data aplikasi dalam satu file JSON di HP. */
class LocalStore(private val file: File) {
    private val state = MutableStateFlow(LocalData())
    val data: StateFlow<LocalData> = state.asStateFlow()
    private var loaded = false

    /** File yang rusak tidak pernah ditimpa: pembacaan gagal dan penulisan ditolak. */
    @Synchronized
    fun load() {
        if (loaded) return
        if (file.exists()) {
            state.value = try {
                BackupCodec.decode(file.readText(Charsets.UTF_8))
            } catch (e: Exception) {
                throw IOException("File data rusak dan tidak diubah. Pulihkan dari cadangan.", e)
            }
        }
        loaded = true
    }

    @Synchronized
    fun <T> update(change: (LocalData) -> Pair<LocalData, T>): T {
        load()
        val (next, result) = change(state.value)
        write(next)
        state.value = next
        return result
    }

    @Synchronized
    fun replaceAll(next: LocalData) {
        if (file.exists()) {
            file.copyTo(File(file.path + ".sebelum-pulih"), overwrite = true)
        }
        write(next)
        state.value = next
        loaded = true
    }

    private fun write(next: LocalData) {
        file.parentFile?.mkdirs()
        val temp = File(file.path + ".tmp")
        FileOutputStream(temp).use { out ->
            out.write(BackupCodec.encode(next).toByteArray(Charsets.UTF_8))
            out.fd.sync()
        }
        if (!temp.renameTo(file)) throw IOException("Data tidak bisa disimpan.")
    }
}

object BackupCodec {
    private const val FORMAT = "kasir-omega-lokal"
    private const val VERSION = 1

    fun encode(data: LocalData): String {
        val root = JSONObject()
        root.put("format", FORMAT)
        root.put("version", VERSION)
        root.put("lastOrderNumber", data.lastOrderNumber)
        data.laundry?.let { l ->
            root.put(
                "laundry",
                JSONObject().put("id", l.id).put("name", l.name).put("address", l.address)
                    .put("phone", l.phone).putTime("createdAt", l.createdAt),
            )
        }
        root.put("services", data.services.toArray { s ->
            JSONObject().put("id", s.id).put("name", s.name).put("price", s.price)
                .put("unit", s.unit).put("active", s.active).putTime("createdAt", s.createdAt)
        })
        root.put("customers", data.customers.toArray { c ->
            JSONObject().put("id", c.id).put("name", c.name).put("phone", c.phone)
                .put("notes", c.notes).putTime("createdAt", c.createdAt)
        })
        root.put("orders", data.orders.toArray { o ->
            JSONObject().put("id", o.id).put("orderNumber", o.orderNumber)
                .put("customerId", o.customerId).put("customerName", o.customerName)
                .put("customerPhone", o.customerPhone).put("itemsSummary", o.itemsSummary)
                .put("notes", o.notes).put("totalAmount", o.totalAmount)
                .put("paidAmount", o.paidAmount).put("status", o.status)
                .put("paymentStatus", o.paymentStatus).put("orderDateKey", o.orderDateKey)
                .put("createdByUid", o.createdByUid).put("createdByName", o.createdByName)
                .putTime("createdAt", o.createdAt)
                .put("items", o.items.toArray { i ->
                    JSONObject().put("serviceId", i.serviceId).put("serviceName", i.serviceName)
                        .put("unit", i.unit).put("unitPrice", i.unitPrice)
                        .put("quantity", i.quantity).put("subtotal", i.subtotal)
                })
        })
        root.put("finance", data.finance.toArray { f ->
            JSONObject().put("id", f.id).put("type", f.type).put("source", f.source)
                .put("amount", f.amount).put("description", f.description)
                .put("dateKey", f.dateKey).putText("orderId", f.orderId)
                .putText("orderNumber", f.orderNumber).putText("customerName", f.customerName)
                .putText("orderCreatedByUid", f.orderCreatedByUid)
                .put("createdByUid", f.createdByUid).put("createdByName", f.createdByName)
                .putTime("createdAt", f.createdAt)
        })
        return root.toString()
    }

    fun decode(text: String): LocalData {
        val root = JSONObject(text.removePrefix("﻿"))
        require(root.optString("format") == FORMAT) { "Ini bukan file cadangan Kasir Omega." }
        require(root.getInt("version") == VERSION) { "Versi file cadangan tidak didukung." }
        val l = root.getJSONObject("laundry")
        val laundryId = l.getString("id")
        return LocalData(
            laundry = Laundry(
                id = laundryId,
                name = l.getString("name"),
                address = l.optString("address", ""),
                phone = l.optString("phone", ""),
                createdAt = l.time("createdAt"),
            ),
            services = root.getJSONArray("services").toList { s ->
                LaundryService(
                    id = s.getString("id"), laundryId = laundryId, name = s.getString("name"),
                    price = s.getLong("price"), unit = s.getString("unit"),
                    active = s.getBoolean("active"), createdAt = s.time("createdAt"),
                )
            },
            customers = root.getJSONArray("customers").toList { c ->
                Customer(
                    id = c.getString("id"), laundryId = laundryId, name = c.getString("name"),
                    phone = c.getString("phone"), notes = c.getString("notes"),
                    createdAt = c.time("createdAt"),
                )
            },
            orders = root.getJSONArray("orders").toList { o ->
                LaundryOrder(
                    id = o.getString("id"), laundryId = laundryId,
                    orderNumber = o.getString("orderNumber"),
                    customerId = o.getString("customerId"),
                    customerName = o.getString("customerName"),
                    customerPhone = o.getString("customerPhone"),
                    items = o.getJSONArray("items").toList { i ->
                        OrderLineItem(
                            serviceId = i.getString("serviceId"),
                            serviceName = i.getString("serviceName"),
                            unit = i.getString("unit"), unitPrice = i.getLong("unitPrice"),
                            quantity = i.getDouble("quantity"), subtotal = i.getLong("subtotal"),
                        )
                    },
                    itemsSummary = o.getString("itemsSummary"), notes = o.getString("notes"),
                    totalAmount = o.getLong("totalAmount"), paidAmount = o.getLong("paidAmount"),
                    status = o.getString("status"), paymentStatus = o.getString("paymentStatus"),
                    orderDateKey = o.getString("orderDateKey"),
                    createdByUid = o.getString("createdByUid"),
                    createdByName = o.getString("createdByName"),
                    createdAt = o.time("createdAt"),
                )
            },
            finance = root.getJSONArray("finance").toList { f ->
                FinanceEntry(
                    id = f.getString("id"), laundryId = laundryId, type = f.getString("type"),
                    source = f.getString("source"), amount = f.getLong("amount"),
                    description = f.getString("description"), dateKey = f.getString("dateKey"),
                    orderId = f.text("orderId"), orderNumber = f.text("orderNumber"),
                    customerName = f.text("customerName"),
                    orderCreatedByUid = f.text("orderCreatedByUid"),
                    createdByUid = f.getString("createdByUid"),
                    createdByName = f.getString("createdByName"),
                    createdAt = f.time("createdAt"),
                )
            },
            lastOrderNumber = root.getLong("lastOrderNumber"),
        )
    }

    private fun <T> List<T>.toArray(map: (T) -> JSONObject): JSONArray {
        val array = JSONArray()
        forEach { array.put(map(it)) }
        return array
    }

    private fun <T> JSONArray.toList(map: (JSONObject) -> T): List<T> =
        (0 until length()).map { map(getJSONObject(it)) }

    private fun JSONObject.putTime(key: String, value: Timestamp?): JSONObject =
        if (value == null) this else put(key, value.millis)

    private fun JSONObject.time(key: String): Timestamp? =
        if (has(key)) Timestamp(getLong(key)) else null

    private fun JSONObject.putText(key: String, value: String?): JSONObject =
        if (value == null) this else put(key, value)

    private fun JSONObject.text(key: String): String? =
        if (has(key)) getString(key) else null
}
