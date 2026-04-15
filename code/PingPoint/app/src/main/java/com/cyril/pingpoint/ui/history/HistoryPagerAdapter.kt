package com.cyril.pingpoint.ui.history

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.cyril.pingpoint.ui.history.list.HistoryListFragment


class HistoryPagerAdapter(
    fragment: Fragment
) : FragmentStateAdapter(fragment) {

    override fun getItemCount(): Int = 2

    override fun createFragment(position: Int): Fragment {
        return when (position) {
            0 -> HistoryListFragment()
            else -> error("Invalid pager position")
        }
    }
}