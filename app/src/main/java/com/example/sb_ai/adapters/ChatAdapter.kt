package com.example.sb_ai.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.sb_ai.databinding.ItemChatMessageBinding
import com.example.sb_ai.models.ChatMessage
import com.example.sb_ai.models.Sender

class ChatAdapter(private val messages: MutableList<ChatMessage>) :
    RecyclerView.Adapter<ChatAdapter.MessageViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val binding = ItemChatMessageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MessageViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val message = messages[position]
        holder.bind(message)
    }

    override fun getItemCount(): Int = messages.size

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    inner class MessageViewHolder(private val binding: ItemChatMessageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(message: ChatMessage) {
            if (message.sender == Sender.USER) {
                binding.userMessageTextView.visibility = View.VISIBLE
                binding.botMessageTextView.visibility = View.GONE
                binding.userMessageTextView.text = message.text
            } else {
                binding.botMessageTextView.visibility = View.VISIBLE
                binding.userMessageTextView.visibility = View.GONE
                binding.botMessageTextView.text = message.text
            }
        }
    }
}
