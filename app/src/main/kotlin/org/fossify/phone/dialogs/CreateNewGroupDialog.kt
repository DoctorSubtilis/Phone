package org.fossify.phone.dialogs

import android.view.View
import androidx.appcompat.app.AlertDialog
import org.fossify.commons.activities.BaseSimpleActivity
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.*
import org.fossify.commons.helpers.ContactsHelper
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.fossify.commons.models.contacts.ContactSource
import org.fossify.commons.models.contacts.Group
import org.fossify.phone.R
import org.fossify.phone.databinding.DialogCreateNewGroupBinding

class CreateNewGroupDialog(
    val activity: BaseSimpleActivity,
    val callback: (newGroup: Group) -> Unit
) {
    init {
        val binding = DialogCreateNewGroupBinding.inflate(activity.layoutInflater)

        activity.getAlertDialogBuilder()
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNegativeButton(org.fossify.commons.R.string.cancel, null)
            .apply {
                activity.setupDialogStuff(binding.root, this, R.string.create_new_group) { alertDialog ->
                    alertDialog.showKeyboard(binding.groupName)
                    alertDialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(View.OnClickListener {
                        val name = binding.groupName.value
                        if (name.isEmpty()) {
                            activity.toast(org.fossify.commons.R.string.empty_name)
                            return@OnClickListener
                        }

                        val contactSources = ArrayList<ContactSource>()
                        ContactsHelper(activity).getContactSources {
                            it.mapTo(contactSources) { source ->
                                ContactSource(source.name, source.type, source.publicName)
                            }

                            activity.runOnUiThread {
                                if (contactSources.size == 1) {
                                    createGroupUnder(name, contactSources.first(), alertDialog)
                                } else if (contactSources.isNotEmpty()) {
                                    val items = ArrayList<RadioItem>()
                                    contactSources.forEachIndexed { index, source ->
                                        items.add(RadioItem(index, source.publicName))
                                    }
                                    RadioGroupDialog(activity, items, titleId = R.string.create_group_under_account) { selected ->
                                        createGroupUnder(name, contactSources[selected as Int], alertDialog)
                                    }
                                }
                            }
                        }
                    })
                }
            }
    }

    private fun createGroupUnder(name: String, contactSource: ContactSource, dialog: AlertDialog) {
        ensureBackgroundThread {
            val newGroup = ContactsHelper(activity).createNewGroup(name, contactSource.name, contactSource.type)
            activity.runOnUiThread {
                newGroup?.let(callback)
                dialog.dismiss()
            }
        }
    }
}
