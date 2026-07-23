package cn.ppps.forwarder.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.PhoneUtils
import cn.ppps.forwarder.utils.Worker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsDeleteWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    private val TAG: String = SmsDeleteWorker::class.java.simpleName

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val smsId = inputData.getLong(Worker.SMS_DELETE_ID, -1L)
            if (smsId <= 0) {
                Log.w(TAG, "Invalid smsId=$smsId, skipping deletion")
                return@withContext Result.failure()
            }

            Log.d(TAG, "Starting auto-delete check for smsId=$smsId")

            // 删除前检查短信是否仍存在
            if (!PhoneUtils.isSmsExist(smsId)) {
                Log.i(TAG, "SMS smsId=$smsId no longer exists, skipping deletion")
                return@withContext Result.success()
            }

            // 执行删除
            val deleted = PhoneUtils.deleteSms(smsId)
            if (deleted) {
                Log.i(TAG, "Auto-delete succeeded for smsId=$smsId")
                Result.success()
            } else {
                Log.e(TAG, "Auto-delete failed for smsId=$smsId")
                Result.failure()
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Auto-delete permission denied (not default SMS app?): ${e.message}")
            Result.failure()
        } catch (e: Exception) {
            Log.e(TAG, "SmsDeleteWorker error: ${e.message}")
            Result.failure()
        }
    }
}
