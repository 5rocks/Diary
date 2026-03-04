package com.example.diaryapp

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.diaryapp.databinding.ActivityMainBinding
import com.example.diaryapp.databinding.ItemEntryBinding
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { getSharedPreferences("local_diary", MODE_PRIVATE) }

    private val entries = mutableListOf<DiaryEntry>()
    private lateinit var adapter: EntryAdapter
    private var editingId: Long? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = getString(R.string.app_name)
        setupList()
        loadEntries()
        setupActions()
        setTodayIfEmpty()
    }

    private fun setupList() {
        adapter = EntryAdapter(
            onEdit = { entry ->
                editingId = entry.id
                binding.dateInput.setText(entry.date)
                binding.titleInput.setText(entry.title)
                binding.moodInput.setText(entry.mood)
                binding.contentInput.setText(entry.content)
                binding.saveButton.text = "수정 저장"
            },
            onDelete = { entry ->
                AlertDialog.Builder(this)
                    .setTitle("일기 삭제")
                    .setMessage("이 일기를 삭제할까요?")
                    .setPositiveButton("삭제") { _, _ ->
                        entries.removeAll { it.id == entry.id }
                        saveEntries()
                        refreshList()
                        if (editingId == entry.id) {
                            clearInputs()
                        }
                    }
                    .setNegativeButton("취소", null)
                    .show()
            }
        )

        binding.entriesRecycler.layoutManager = LinearLayoutManager(this)
        binding.entriesRecycler.adapter = adapter
    }

    private fun setupActions() {
        binding.saveButton.setOnClickListener {
            val date = binding.dateInput.text?.toString()?.trim().orEmpty()
            val title = binding.titleInput.text?.toString()?.trim().orEmpty()
            val mood = binding.moodInput.text?.toString()?.trim().orEmpty()
            val content = binding.contentInput.text?.toString()?.trim().orEmpty()

            if (title.isBlank() || content.isBlank()) {
                Toast.makeText(this, "제목과 내용은 필수입니다.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            val resolvedDate = if (date.isBlank()) todayString() else date
            val targetId = editingId

            if (targetId == null) {
                val newId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
                entries.add(
                    DiaryEntry(
                        id = newId,
                        date = resolvedDate,
                        title = title,
                        mood = mood,
                        content = content,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            } else {
                val idx = entries.indexOfFirst { it.id == targetId }
                if (idx >= 0) {
                    entries[idx] = entries[idx].copy(
                        date = resolvedDate,
                        title = title,
                        mood = mood,
                        content = content,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }

            saveEntries()
            refreshList()
            clearInputs()
            Toast.makeText(this, "저장되었습니다.", Toast.LENGTH_SHORT).show()
        }

        binding.clearButton.setOnClickListener {
            clearInputs()
        }
    }

    private fun refreshList() {
        val sorted = entries.sortedByDescending { it.updatedAt }
        adapter.submit(sorted)
        binding.emptyText.visibility = if (sorted.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun clearInputs() {
        editingId = null
        binding.titleInput.setText("")
        binding.moodInput.setText("")
        binding.contentInput.setText("")
        setTodayIfEmpty()
        binding.saveButton.text = getString(R.string.save_entry)
    }

    private fun setTodayIfEmpty() {
        if (binding.dateInput.text.isNullOrBlank()) {
            binding.dateInput.setText(todayString())
        }
    }

    private fun todayString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun loadEntries() {
        try {
            val raw = prefs.getString("entries_json", "[]") ?: "[]"
            entries.clear()

            val jsonArray = JSONArray(raw)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                entries.add(
                    DiaryEntry(
                        id = obj.getLong("id"),
                        date = obj.optString("date", ""),
                        title = obj.optString("title", ""),
                        mood = obj.optString("mood", ""),
                        content = obj.optString("content", ""),
                        updatedAt = obj.optLong("updatedAt", 0L)
                    )
                )
            }
        } catch (_: Exception) {
            entries.clear()
            prefs.edit().putString("entries_json", "[]").apply()
        }

        refreshList()
    }

    private fun saveEntries() {
        val jsonArray = JSONArray()
        entries.forEach { entry ->
            val obj = JSONObject()
            obj.put("id", entry.id)
            obj.put("date", entry.date)
            obj.put("title", entry.title)
            obj.put("mood", entry.mood)
            obj.put("content", entry.content)
            obj.put("updatedAt", entry.updatedAt)
            jsonArray.put(obj)
        }
        prefs.edit().putString("entries_json", jsonArray.toString()).apply()
    }
}

data class DiaryEntry(
    val id: Long,
    val date: String,
    val title: String,
    val mood: String,
    val content: String,
    val updatedAt: Long
)

class EntryAdapter(
    private val onEdit: (DiaryEntry) -> Unit,
    private val onDelete: (DiaryEntry) -> Unit
) : RecyclerView.Adapter<EntryAdapter.EntryViewHolder>() {

    private val items = mutableListOf<DiaryEntry>()

    fun submit(newItems: List<DiaryEntry>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): EntryViewHolder {
        val inflater = android.view.LayoutInflater.from(parent.context)
        val binding = ItemEntryBinding.inflate(inflater, parent, false)
        return EntryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {
        holder.bind(items[position], onEdit, onDelete)
    }

    override fun getItemCount(): Int = items.size

    class EntryViewHolder(private val binding: ItemEntryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(item: DiaryEntry, onEdit: (DiaryEntry) -> Unit, onDelete: (DiaryEntry) -> Unit) {
            binding.titleText.text = item.title
            binding.dateMoodText.text = if (item.mood.isBlank()) item.date else "${item.date} | ${item.mood}"
            binding.contentText.text = item.content
            binding.editButton.setOnClickListener { onEdit(item) }
            binding.deleteButton.setOnClickListener { onDelete(item) }
        }
    }
}
