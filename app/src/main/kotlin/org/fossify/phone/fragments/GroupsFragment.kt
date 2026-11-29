package org.fossify.phone.fragments

import android.content.Context
import android.content.Intent
import android.util.AttributeSet
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.models.contacts.Contact
import org.fossify.commons.models.contacts.Group
import org.fossify.phone.R
import org.fossify.phone.activities.GroupContactsActivity
import org.fossify.phone.activities.MainActivity
import org.fossify.phone.activities.SimpleActivity
import org.fossify.phone.adapters.GroupsAdapter
import org.fossify.phone.databinding.FragmentGroupsBinding
import org.fossify.phone.databinding.FragmentLettersLayoutBinding
import org.fossify.phone.dialogs.CreateNewGroupDialog
import org.fossify.phone.extensions.config
import org.fossify.phone.helpers.GROUP
import org.fossify.phone.interfaces.RefreshItemsListener
import java.util.Locale

class GroupsFragment(
    context: Context,
    attributeSet: AttributeSet
) : MyViewPagerFragment<MyViewPagerFragment.LettersInnerBinding>(context, attributeSet),
    RefreshItemsListener {

    private lateinit var binding: FragmentGroupsBinding
    private lateinit var lettersBinding: FragmentLettersLayoutBinding
    private var allGroups = ArrayList<Group>()

    override fun onFinishInflate() {
        super.onFinishInflate()
        binding = FragmentGroupsBinding.bind(this)
        lettersBinding = FragmentLettersLayoutBinding.bind(binding.root)
        innerBinding = LettersInnerBinding(lettersBinding)
    }

    override fun setupFragment() {
        lettersBinding.fragmentPlaceholder.text = context.getString(R.string.no_group_created)
        lettersBinding.fragmentPlaceholder2.apply {
            text = context.getString(R.string.create_group)
            underlineText()
            setOnClickListener { showNewGroupDialog() }
        }
        binding.groupsFragmentFab.setOnClickListener { showNewGroupDialog() }
    }

    override fun setupColors(textColor: Int, primaryColor: Int, properPrimaryColor: Int) {
        lettersBinding.apply {
            fragmentPlaceholder.setTextColor(textColor)
            fragmentPlaceholder2.setTextColor(properPrimaryColor)
            (fragmentList.adapter as? GroupsAdapter)?.updateTextColor(textColor)
        }
    }

    override fun refreshItems(invalidate: Boolean, callback: (() -> Unit)?) {
        if (allGroups.isNotEmpty()) {
            updateGroups(allGroups)
        }

        ContactsHelper(context).getContacts(showOnlyContactsWithNumbers = true) { contacts ->
            ContactsHelper(context).getStoredGroups { storedGroups ->
                val mutableGroups = ArrayList(storedGroups)
                contacts.forEach { contact ->
                    contact.groups.forEach { contactGroup ->
                        mutableGroups.firstOrNull { it.id == contactGroup.id }?.addContact()
                    }
                }

                mutableGroups.sortWith(
                    compareBy { it.title.lowercase(Locale.getDefault()).normalizeString() }
                )
                allGroups = mutableGroups

                activity?.runOnUiThread {
                    updateGroups(mutableGroups)
                    callback?.invoke()
                }
            }
        }
    }

    private fun updateGroups(groups: ArrayList<Group>) {
        lettersBinding.apply {
            fragmentPlaceholder.beVisibleIf(groups.isEmpty())
            fragmentPlaceholder2.beVisibleIf(groups.isEmpty())
            fragmentList.beVisibleIf(groups.isNotEmpty())
        }

        val adapter = lettersBinding.fragmentList.adapter as? GroupsAdapter
        if (adapter == null) {
            GroupsAdapter(
                activity = activity as SimpleActivity,
                groups = groups,
                refreshItemsListener = this,
                recyclerView = lettersBinding.fragmentList
            ) { selected ->
                activity?.hideKeyboard()
                val intent = Intent(activity, GroupContactsActivity::class.java).apply {
                    putExtra(GROUP, selected as Group)
                }
                activity?.startActivity(intent)
            }.apply {
                lettersBinding.fragmentList.adapter = this
            }

            if (context.areSystemAnimationsEnabled) {
                lettersBinding.fragmentList.scheduleLayoutAnimation()
            }
        } else {
            adapter.updateItems(groups)
        }
    }

    private fun showNewGroupDialog() {
        CreateNewGroupDialog(activity as SimpleActivity) {
            (activity as? MainActivity)?.refreshFragments()
        }
    }

    override fun onSearchClosed() {
        (lettersBinding.fragmentList.adapter as? GroupsAdapter)?.updateItems(allGroups)
        lettersBinding.fragmentPlaceholder.beVisibleIf(allGroups.isEmpty())
    }

    override fun onSearchQueryChanged(text: String) {
        val fixedText = text.trim()
        val filtered = allGroups.filter { it.title.contains(fixedText, true) } as ArrayList
        lettersBinding.fragmentPlaceholder.beVisibleIf(filtered.isEmpty())
        if (filtered.isEmpty()) {
            lettersBinding.fragmentPlaceholder.text = context.getString(org.fossify.commons.R.string.no_items_found)
        } else {
            lettersBinding.fragmentPlaceholder.text = context.getString(R.string.no_group_created)
        }
        (lettersBinding.fragmentList.adapter as? GroupsAdapter)?.updateItems(filtered, fixedText)
    }

    fun showContactThumbnailsChanged(showThumbnails: Boolean) {
        (lettersBinding.fragmentList.adapter as? GroupsAdapter)?.apply {
            showContactThumbnails = showThumbnails
            notifyDataSetChanged()
        }
    }

}
