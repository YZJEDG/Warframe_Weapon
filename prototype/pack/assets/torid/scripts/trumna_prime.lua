local default = require("tacz_default_state_machine_v2")
local ALT_TRACK = default.static_track_top.value
local alt_state = {}
local M = setmetatable({}, {__index = default})

local function read_alt_seq(context)
    if context.getTrumnaAltFireSeq then
        local ok, val = pcall(function() return context:getTrumnaAltFireSeq() end)
        if ok and type(val) == "number" then
            return val
        end
    end
    return 0
end

function alt_state.entry(this, context)
    this.lastSeq = read_alt_seq(context)
end

function alt_state.update(this, context)
    local seq = read_alt_seq(context)
    if seq ~= this.lastSeq then
        this.lastSeq = seq
        local track = context:getTrack(default.STATIC_TRACK_LINE, ALT_TRACK)
        context:runAnimation("alt_fire", track, false, PLAY_ONCE_STOP, 0.04)
    end
end

function M:initialize(context)
    default.initialize(self, context)
    context:ensureTracksAmount(default.STATIC_TRACK_LINE, ALT_TRACK + 1)
end

function M:states()
    local states = default.states(self)
    table.insert(states, alt_state)
    return states
end

return M
