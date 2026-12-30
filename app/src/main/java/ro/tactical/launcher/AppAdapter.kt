package ro.tactical.launcher

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class AppEntry(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class AppAdapter(
    private val onClick: (AppEntry) -> Unit
) : RecyclerView.Adapter<AppAdapter.VH>() {

    private val items = mutableListOf<AppEntry>()
    var oliveTintEnabled: Boolean = true
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    // Subtle olive-khaki desaturation filter so bright icons feel like tactical instruments
    private val oliveFilter: ColorMatrixColorFilter by lazy {
        val sat = ColorMatrix().apply { setSaturation(0.28f) }
        val tint = ColorMatrix(
            floatArrayOf(
                0.95f, 0f, 0f, 0f, 10f,
                0f, 1.00f, 0f, 0f, 14f,
                0f, 0f, 0.78f, 0f, 4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        sat.postConcat(tint)
        ColorMatrixColorFilter(sat)
    }

    fun submit(list: List<AppEntry>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        holder.icon.setImageDrawable(item.icon)
        holder.icon.colorFilter = if (oliveTintEnabled) oliveFilter else null
        holder.label.text = item.label
        holder.itemView.setOnClickListener { onClick(item) }
    }

    override fun getItemCount(): Int = items.size

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val icon: ImageView = v.findViewById(R.id.appIcon)
        val label: TextView = v.findViewById(R.id.appLabel)
    }
}
