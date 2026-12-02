package org.eu.exodus_privacy.exodusprivacy.fragments.trackers

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.GridLayoutManager
import dagger.hilt.android.AndroidEntryPoint
import org.eu.exodus_privacy.exodusprivacy.ExodusUpdateService
import org.eu.exodus_privacy.exodusprivacy.R
import org.eu.exodus_privacy.exodusprivacy.databinding.FragmentTrackersBinding
import org.eu.exodus_privacy.exodusprivacy.fragments.trackers.model.TrackersRVAdapter
import org.eu.exodus_privacy.exodusprivacy.utils.getColumnScreen
import org.eu.exodus_privacy.exodusprivacy.utils.openURL
import javax.inject.Inject

@AndroidEntryPoint
class TrackersFragment : Fragment(R.layout.fragment_trackers) {

    private var _binding: FragmentTrackersBinding? = null
    private val binding get() = _binding!!

    private val viewModel: TrackersViewModel by viewModels()
	
	@Inject
    lateinit var customTabsIntent: CustomTabsIntent
	
	companion object {
		private const val topTrackersURL = "https://reports.exodus-privacy.eu.org/trackers/stats/"
	}

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTrackersBinding.bind(view)
        postponeEnterTransition()
        view.doOnPreDraw { startPostponedEnterTransition() }
		
		val toolbar = binding.toolbarTrackers
        toolbar.menu.clear()
        toolbar.inflateMenu(R.menu.trackers_menu)
		toolbar.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.top_trackers -> {
                    openURL(
                        customTabsIntent,
                        view.context,
                        topTrackersURL,
                    )
                }
            }
            true
        }

        // Adjust UI components for edge to edge
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.updatePadding(left = insets.left, right = insets.right, top = insets.top, bottom = insets.bottom)
            WindowInsetsCompat.CONSUMED
        }

        val trackersRVAdapter =
            TrackersRVAdapter(false, R.id.trackersFragment)
        binding.trackersListRV.apply {
            adapter = trackersRVAdapter
            layoutManager = GridLayoutManager(context, getColumnScreen(context))
        }

        // Setup Shimmer Layout
        (1..10).forEach { _ ->
            val parent = binding.shimmerPlaceHolderLayout
            val shimmerLayout = LayoutInflater.from(view.context)
                .inflate(R.layout.shimmer_layout_tracker_item, parent, false)
            parent.addView(shimmerLayout)
        }

        viewModel.trackersList.observe(viewLifecycleOwner) { list ->
            if (!list.isNullOrEmpty()) {
                val sortedList = list.sortedByDescending { it.exodusApplications.size }
                binding.swipeRefreshLayout.visibility = View.VISIBLE
                binding.shimmerLayout.visibility = View.GONE
                trackersRVAdapter.submitList(sortedList)
                binding.toolbarTrackers.title = trackersRVAdapter.itemCount.toString() + " " + getString(R.string.trackers)
            } else {
                binding.swipeRefreshLayout.visibility = View.VISIBLE
                binding.shimmerLayout.visibility = View.VISIBLE
                binding.toolbarTrackers.title = getString(R.string.trackers)
            }
        }

        binding.swipeRefreshLayout.setOnRefreshListener {
            binding.swipeRefreshLayout.isRefreshing = false
            if (!ExodusUpdateService.IS_SERVICE_RUNNING) {
                val intent = Intent(view.context, ExodusUpdateService::class.java)
                intent.apply {
                    action = ExodusUpdateService.START_SERVICE
                    activity?.startService(this)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
