package com.srr.myapplication.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.srr.myapplication.model.AnalyticsEvent
import com.srr.myapplication.model.AppLog
import com.srr.myapplication.model.Product
import com.srr.myapplication.model.QuotationRequest
import com.srr.myapplication.model.User
import com.srr.myapplication.util.DummyData
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirebaseRepository {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    fun getCurrentUserUid(): String? = auth.currentUser?.uid

    suspend fun saveUser(user: User) {
        if (user.uid.isEmpty()) return
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("users").document(user.uid).set(user, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getUser(uid: String): User? {
        if (uid.isEmpty()) return null
        return try {
            withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("users").document(uid).get().await()
                if (snapshot.exists()) {
                    val user = snapshot.toObject(User::class.java)
                    user?.copy(uid = snapshot.id)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun getUserByPhone(phone: String): User? {
        if (phone.isEmpty()) return null
        return try {
            withTimeoutOrNull(2500L) {
                val query = firestore.collection("users")
                    .whereEqualTo("phone", phone)
                    .get()
                    .await()
                if (!query.isEmpty) {
                    val doc = query.documents[0]
                    doc.toObject(User::class.java)?.copy(uid = doc.id)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    suspend fun deleteUserByPhone(phone: String) {
        try {
            withTimeoutOrNull(2500L) {
                val query = firestore.collection("users")
                    .whereEqualTo("phone", phone)
                    .get()
                    .await()
                for (document in query.documents) {
                    firestore.collection("users").document(document.id).delete().await()
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteUser(uid: String) {
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("users").document(uid).delete().await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun saveQuotationRequest(request: QuotationRequest) {
        try {
            withTimeoutOrNull(2500L) {
                val id = firestore.collection("quotations").document().id
                val finalRequest = request.copy(id = id)
                firestore.collection("quotations").document(id).set(finalRequest).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getProducts(): List<Product> {
        return try {
            val result = withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("products").get().await()
                if (snapshot.isEmpty) {
                    DummyData.allProducts
                } else {
                    val products = snapshot.toObjects(Product::class.java)
                    if (products.isEmpty()) DummyData.allProducts else products
                }
            }
            result ?: DummyData.allProducts
        } catch (e: Exception) {
            e.printStackTrace()
            DummyData.allProducts
        }
    }

    suspend fun getAllUsers(): List<User> {
        return try {
            val result = withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("users").get().await()
                snapshot.documents.mapNotNull { doc ->
                    doc.toObject(User::class.java)?.copy(uid = doc.id)
                }
            }
            result ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun updateApprovalStatus(uid: String, approved: Boolean) {
        if (uid.isEmpty()) return
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("users").document(uid).update(
                    mapOf(
                        "isApproved" to approved,
                        "isPending" to false
                    )
                ).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getAllQuotations(): List<QuotationRequest> {
        return try {
            val result = withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("quotations").get().await()
                snapshot.toObjects(QuotationRequest::class.java).sortedByDescending { it.timestamp }
            }
            result ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun assignTechnician(quotationId: String, tech: User) {
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("quotations").document(quotationId).update(
                    mapOf(
                        "assignedTechnicianId" to tech.uid,
                        "assignedTechnicianName" to tech.name,
                        "status" to "Assigned"
                    )
                ).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun updateQuotationStatus(quotationId: String, status: String, comments: String? = null, price: Double? = null) {
        val updates = mutableMapOf<String, Any>("status" to status)
        if (comments != null) updates["technicianComments"] = comments
        if (price != null) updates["finalPrice"] = price
        
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("quotations").document(quotationId).update(updates).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun addOrUpdateProduct(product: Product) {
        try {
            withTimeoutOrNull(2500L) {
                val id = if (product.id.isEmpty()) firestore.collection("products").document().id else product.id
                val finalProduct = product.copy(id = id)
                firestore.collection("products").document(id).set(finalProduct, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun deleteProduct(productId: String) {
        try {
            withTimeoutOrNull(2500L) {
                firestore.collection("products").document(productId).delete().await()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    suspend fun getAppLogs(): List<AppLog> {
        return try {
            val result = withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("app_logs")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(100)
                    .get().await()
                snapshot.toObjects(AppLog::class.java)
            }
            result ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getAnalytics(): List<AnalyticsEvent> {
        return try {
            val result = withTimeoutOrNull(2500L) {
                val snapshot = firestore.collection("analytics")
                    .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
                    .limit(200)
                    .get().await()
                snapshot.toObjects(AnalyticsEvent::class.java)
            }
            result ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }
}
