package org.fossify.phone.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.Group
import org.fossify.phone.R
import org.fossify.phone.adapters.ContactsAdapter
import org.fossify.phone.databinding.ActivityGroupContactsBinding
import org.fossify.phone.extensions.handleGenericContactClick
import org.fossify.phone.extensions.startContactDetailsIntent
import org.fossify.phone.helpers.GROUP

class GroupContactsActivity : SimpleActivity() {
    private var groupContacts = ArrayList<Contact>()
    private lateinit var group: Group
    private val binding by viewBinding(ActivityGroupContactsBinding::inflate)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        group = intent.extras?.getSerializable(GROUP) as Group
        binding.groupContactsToolbar.title = group.title
        binding.groupContactsToolbar.inflateMenu(R.menu.menu_group)
        binding.groupContactsToolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.send_sms_to_group -> sendSMS()
                R.id.send_email_to_group -> sendEmail()
                else -> return@setOnMenuItemClickListener false
            }
            true
        }
        setupEdgeToEdge(padBottomImeAndSystem = listOf(binding.groupContactsWrapper))
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.groupContactsAppbar, NavigationIcon.Arrow)
        refreshContacts()
    }

    private fun refreshContacts() {
        ContactsHelper(this).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            val filtered = contacts.filter { contact ->
                contact.groups.any { it.id == group.id }
            } as ArrayList<Contact>
            groupContacts = filtered
            runOnUiThread { updateContacts(filtered) }
        }
    }

    private fun updateContacts(contacts: ArrayList<Contact>) {
        binding.groupContactsPlaceholder.beVisibleIf(contacts.isEmpty())
        binding.groupContactsList.beVisibleIf(contacts.isNotEmpty())

        val adapter = binding.groupContactsList.adapter as? ContactsAdapter
        if (adapter == null) {
            ContactsAdapter(
                activity = this,
                contacts = contacts,
                recyclerView = binding.groupContactsList,
                showDeleteButton = false,
                itemClick = { startContactDetails(it as Contact) },
                profileIconClick = { startContactDetails(it as Contact) }
            ).apply {
                binding.groupContactsList.adapter = this
            }
        } else {
            adapter.updateItems(contacts)
        }
    }

    private fun startContactDetails(contact: Contact) {
        handleGenericContactClick(contact)
    }

    private fun sendSMS() {
        if (groupContacts.isEmpty()) {
            toast(org.fossify.commons.R.string.no_contacts_found)
            return
        }
        val numbers = groupContacts
            .flatMap { it.phoneNumbers }
            .map { it.value }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(";")
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("smsto:$numbers")
        }
        startActivity(intent)
    }

    private fun sendEmail() {
        if (groupContacts.isEmpty()) {
            toast(org.fossify.commons.R.string.no_contacts_found)
            return
        }
        val emails = groupContacts
            .flatMap { it.emails }
            .map { it.value }
            .filter { it.isNotBlank() }
            .distinct()
            .toTypedArray()
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_EMAIL, emails)
        }
        startActivity(intent)
    }
}
