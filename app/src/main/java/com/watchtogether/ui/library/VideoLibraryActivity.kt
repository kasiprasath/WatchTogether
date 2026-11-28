package com.watchtogether.ui.library

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.watchtogether.R
import com.watchtogether.ui.setContentViewWithInsets
import com.watchtogether.data.model.VideoItem
import com.watchtogether.databinding.ActivityVideoLibraryBinding
import com.watchtogether.ui.discovery.DiscoveryActivity
import com.watchtogether.ui.library.VideoLibraryViewModel.Filter
import com.watchtogether.ui.player.PlayerActivity
import com.watchtogether.util.PermissionHelper
import kotlinx.coroutines.launch

class VideoLibraryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVideoLibraryBinding
    private val viewModel: VideoLibraryViewModel by viewModels()
    private lateinit var videoAdapter: VideoAdapter

    private var isHost: Boolean = false
    private var hostAddress: String? = null
    private var currentFolders: List<String> = emptyList()
    private val requestVideoAccess = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshVideos()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityVideoLibraryBinding.inflate(layoutInflater)
        setContentViewWithInsets(binding.root)

        isHost = intent.getBooleanExtra(DiscoveryActivity.EXTRA_IS_HOST, false)
        hostAddress = intent.getStringExtra(DiscoveryActivity.EXTRA_HOST_ADDRESS)

        setupUI()
        observeState()
    }

    override fun onResume() {
        super.onResume()
        refreshVideos()
    }

    private fun refreshVideos() {
        binding.manageVideoAccess.visibility =
            if (PermissionHelper.hasFullVideoAccess(this)) View.GONE else View.VISIBLE
        viewModel.loadVideos()
    }

    private fun setupUI() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.video_library)

        binding.toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.manageVideoAccess.setOnClickListener {
            requestVideoAccess.launch(PermissionHelper.videoPermissions())
        }

        videoAdapter = VideoAdapter { video ->
            onVideoSelected(video)
        }

        binding.recyclerVideos.apply {
            layoutManager = GridLayoutManager(this@VideoLibraryActivity, 2)
            adapter = videoAdapter
            setHasFixedSize(true)
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadVideos()
        }

        binding.chipGroupFolders.isSelectionRequired = true
        binding.chipAll.setOnClickListener { viewModel.selectFilter(Filter.All) }
        binding.chipRecent.setOnClickListener { viewModel.selectFilter(Filter.Recent) }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    updateUI(state)
                }
            }
        }
    }

    private fun updateUI(state: VideoLibraryViewModel.LibraryUiState) {
        binding.swipeRefresh.isRefreshing = state.isLoading

        if (state.videos.isEmpty() && !state.isLoading) {
            binding.emptyState.visibility =
                if (PermissionHelper.hasVideoAccess(this)) View.VISIBLE else View.GONE
            binding.recyclerVideos.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.recyclerVideos.visibility = View.VISIBLE
        }

        videoAdapter.submitList(state.videos)

        // Update folder chips only when folders change
        if (state.folders != currentFolders) {
            currentFolders = state.folders
            binding.chipGroupFolders.removeViews(2, binding.chipGroupFolders.childCount - 2)
            state.folders.forEach { folder ->
                val chip = com.google.android.material.chip.Chip(this).apply {
                    text = folder
                    isCheckable = true
                    setOnClickListener { viewModel.selectFilter(Filter.Folder(folder)) }
                }
                binding.chipGroupFolders.addView(chip)
            }
        }
        val checkedChipId = when (val filter = state.filter) {
            Filter.All -> binding.chipAll.id
            Filter.Recent -> binding.chipRecent.id
            is Filter.Folder -> binding.chipGroupFolders
                .getChildAt(2 + state.folders.indexOf(filter.name)).id
        }
        binding.chipGroupFolders.check(checkedChipId)
    }

    private fun onVideoSelected(video: VideoItem) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra(DiscoveryActivity.EXTRA_IS_HOST, isHost)
            putExtra(DiscoveryActivity.EXTRA_HOST_ADDRESS, hostAddress)
            putExtra(PlayerActivity.EXTRA_VIDEO_PATH, video.path)
            putExtra(PlayerActivity.EXTRA_VIDEO_TITLE, video.title)
        }
        startActivity(intent)
    }
}
